package carpool.repository;

import carpool.dto.ApplicationHistoryResult;
import carpool.dto.ApplicationHistorySearchCondition;
import carpool.dto.ApplicationResultRow;
import carpool.dto.ApplicationStatusHistoryRow;
import carpool.dto.CarpoolDetailDto;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SqlParameterValue;

/** DB 접근. SpringConfig에서 Bean 등록. */
public class CarpoolRepository {
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public CarpoolRepository(DataSource dataSource) {
        this.dataSource = dataSource;
        this.jdbcTemplate = new JdbcTemplate(dataSource);
    }

    /** 기존 검색 결과 record의 필드 및 순서 유지. */
    public record SearchResult(long postId, String departure, String destination,
                               LocalDateTime departureTime, String vehicleModel,
                               int fare, int remainingSeats, String status) {}

    /** 기존 서명 유지. PreparedStatement 동적 SQL, 승인 인원 합계로 잔여석 계산. */
    public List<SearchResult> findCarpools(String departure, String destination,
                                           LocalDate departureDate, String status) throws SQLException {
        StringBuilder sql = new StringBuilder("""
                SELECT p.게시글번호, p.출발지역명, p.도착지역명, p.출발일시, v.차종,
                       p.비용, p.모집인원 - NVL(a.승인인원, 0) AS 잔여좌석, p.게시상태
                  FROM 카풀게시글 p
                  JOIN 차량 v ON v.차량번호 = p.차량번호
                  LEFT JOIN (
                      SELECT 게시글번호, SUM(탑승인원수) AS 승인인원
                        FROM 카풀신청
                       WHERE 신청상태 = '승인'
                       GROUP BY 게시글번호
                  ) a ON a.게시글번호 = p.게시글번호
                 WHERE 1 = 1
                """);
        List<Object> parameters = new ArrayList<>();
        if (departure != null && !departure.isBlank()) {
            sql.append(" AND INSTR(p.출발지역명, ?) > 0");
            parameters.add(departure.strip());
        }
        if (destination != null && !destination.isBlank()) {
            sql.append(" AND INSTR(p.도착지역명, ?) > 0");
            parameters.add(destination.strip());
        }
        if (departureDate != null) {
            sql.append(" AND p.출발일시 >= ? AND p.출발일시 < ?");
            parameters.add(Date.valueOf(departureDate));
            parameters.add(Date.valueOf(departureDate.plusDays(1)));
        }
        if (status != null && !status.isBlank()) {
            sql.append(" AND p.게시상태 = ?");
            parameters.add(status.strip());
        }
        sql.append(" ORDER BY p.출발일시, p.게시글번호");

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            List<SearchResult> results = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    results.add(new SearchResult(rows.getLong("게시글번호"), rows.getString("출발지역명"),
                            rows.getString("도착지역명"), rows.getTimestamp("출발일시").toLocalDateTime(),
                            rows.getString("차종"), rows.getInt("비용"), rows.getInt("잔여좌석"),
                            rows.getString("게시상태")));
                }
            }
            return results;
        }
    }

    /** 기존 서명 유지. PreparedStatement 동적 SQL, 신청 결과와 상태 변경 이력 분리. */
    public ApplicationHistoryResult findHistory(String memberId,
                                                ApplicationHistorySearchCondition condition) throws SQLException {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        ApplicationHistorySearchCondition filter =
                condition == null ? ApplicationHistorySearchCondition.empty() : condition;

        StringBuilder sql = new StringBuilder("""
                SELECT a.신청번호, p.출발지역명, p.도착지역명, a.탑승인원수, a.신청일시, a.신청상태,
                       h.신청이력번호, h.변경전상태, h.변경후상태, h.변경일시
                  FROM 카풀신청 a
                  JOIN 카풀게시글 p ON p.게시글번호 = a.게시글번호
                  LEFT JOIN 신청상태이력 h ON h.신청번호 = a.신청번호
                 WHERE a.회원ID = ?
                """);
        List<Object> parameters = new ArrayList<>();
        parameters.add(memberId);

        if (filter.hasDeparture()) {
            sql.append(" AND INSTR(p.출발지역명, ?) > 0");
            parameters.add(filter.departure());
        }
        if (filter.hasDestination()) {
            sql.append(" AND INSTR(p.도착지역명, ?) > 0");
            parameters.add(filter.destination());
        }
        if (filter.hasApplicationDate()) {
            sql.append(" AND a.신청일시 >= ? AND a.신청일시 < ?");
            parameters.add(Date.valueOf(filter.applicationDate()));
            parameters.add(Date.valueOf(filter.applicationDate().plusDays(1)));
        }
        if (filter.hasStatus()) {
            sql.append(" AND a.신청상태 = ?");
            parameters.add(filter.status());
        }
        sql.append(" ORDER BY a.신청일시 DESC, a.신청번호 DESC, h.변경일시 ASC, h.신청이력번호 ASC");

        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < parameters.size(); i++) {
                statement.setObject(i + 1, parameters.get(i));
            }
            Map<Long, ApplicationResultRow> applications = new LinkedHashMap<>();
            List<ApplicationStatusHistoryRow> statusHistories = new ArrayList<>();
            try (ResultSet rows = statement.executeQuery()) {
                while (rows.next()) {
                    long applicationId = rows.getLong("신청번호");
                    if (!applications.containsKey(applicationId)) {
                        applications.put(applicationId, new ApplicationResultRow(
                                applicationId,
                                rows.getString("출발지역명"),
                                rows.getString("도착지역명"),
                                rows.getInt("탑승인원수"),
                                rows.getTimestamp("신청일시").toLocalDateTime(),
                                rows.getString("신청상태")
                        ));
                    }
                    long historyId = rows.getLong("신청이력번호");
                    if (!rows.wasNull()) {
                        statusHistories.add(new ApplicationStatusHistoryRow(
                                historyId,
                                applicationId,
                                rows.getString("변경전상태"),
                                rows.getString("변경후상태"),
                                rows.getTimestamp("변경일시").toLocalDateTime()
                        ));
                    }
                }
            }
            return new ApplicationHistoryResult(new ArrayList<>(applications.values()), statusHistories);
        }
    }

    /** 게시글번호_SEQ로 번호 생성, 모집중 상태로 INSERT (JdbcTemplate). */
    public long insertCarpool(
            String memberId,
            String vehiclePlate,
            String departure,
            String departureDetail,
            String destination,
            String destinationDetail,
            LocalDateTime departureTime,
            int capacity,
            int fare
    ) {
        validateCarpoolWriteInput(memberId, vehiclePlate, departure, destination, departureTime, capacity, fare);

        String normalizedDeparture = departure.strip();
        String normalizedDepartureDetail = normalizeOptionalText(departureDetail);
        String normalizedDestination = destination.strip();
        String normalizedDestinationDetail = normalizeOptionalText(destinationDetail);

        String nextIdSql = "SELECT 게시글번호_SEQ.NEXTVAL FROM DUAL";
        String insertSql = """
                INSERT INTO 카풀게시글 (
                    게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치,
                    출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, '모집중', SYSDATE, ?, ?)
                """;
        try {
            Long postId = jdbcTemplate.queryForObject(nextIdSql, Long.class);
            if (postId == null) {
                throw new IllegalStateException("게시글 번호 생성에 실패했습니다.");
            }
            int inserted = jdbcTemplate.update(
                    insertSql,
                    postId,
                    normalizedDeparture,
                    new SqlParameterValue(Types.VARCHAR, normalizedDepartureDetail),
                    normalizedDestination,
                    new SqlParameterValue(Types.VARCHAR, normalizedDestinationDetail),
                    new SqlParameterValue(Types.TIMESTAMP, Timestamp.valueOf(departureTime)),
                    capacity,
                    fare,
                    memberId,
                    vehiclePlate
            );
            if (inserted != 1) {
                throw new IllegalStateException("카풀 게시글 등록에 실패했습니다.");
            }
            return postId;
        } catch (DataAccessException e) {
            throw translateCarpoolWriteException(e, "카풀 게시글 등록 중 DB 오류가 발생했습니다.");
        }
    }

    private static void validateCarpoolWriteInput(
            String memberId,
            String vehiclePlate,
            String departure,
            String destination,
            LocalDateTime departureTime,
            int capacity,
            int fare
    ) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        if (vehiclePlate == null || vehiclePlate.isBlank()) {
            throw new IllegalArgumentException("차량번호는 필수입니다.");
        }
        if (departure == null || departure.isBlank()) {
            throw new IllegalArgumentException("출발 지역명은 필수입니다.");
        }
        if (destination == null || destination.isBlank()) {
            throw new IllegalArgumentException("도착 지역명은 필수입니다.");
        }
        if (departureTime == null) {
            throw new IllegalArgumentException("출발 일시는 필수입니다.");
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("모집 인원은 1명 이상이어야 합니다.");
        }
        if (fare < 0) {
            throw new IllegalArgumentException("비용은 0원 이상이어야 합니다.");
        }
    }

    private static RuntimeException translateCarpoolWriteException(DataAccessException e, String fallbackMessage) {
        if (e instanceof DataIntegrityViolationException) {
            return new IllegalArgumentException("운전자, 차량 또는 게시글 입력 정보가 올바르지 않습니다.", e);
        }
        if (e.getCause() instanceof SQLException sqlEx) {
            if (sqlEx.getErrorCode() == 20011) {
                return new IllegalArgumentException("본인이 등록한 차량만 게시글에 사용할 수 있습니다.", e);
            }
            if (sqlEx.getErrorCode() == 20012) {
                return new IllegalArgumentException("모집 인원은 운전석을 뺀 좌석 수 이하여야 합니다.", e);
            }
            if (sqlEx.getErrorCode() == 20013) {
                return new IllegalArgumentException("등록되지 않은 차량번호입니다.", e);
            }
        }
        return new IllegalStateException(fallbackMessage, e);
    }

    private static String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }

    private static final String CARPOOL_DETAIL_SELECT = """
            SELECT p.게시글번호, p.출발지역명, p.출발상세위치, p.도착지역명, p.도착상세위치,
                   p.출발일시, p.회원ID, m.이름, p.차량번호, v.차종, v.좌석수,
                   d.면허인증상태, p.모집인원, NVL(a.승인인원, 0) AS 승인인원,
                   p.모집인원 - NVL(a.승인인원, 0) AS 잔여좌석, p.비용, p.게시상태
              FROM 카풀게시글 p
              JOIN 차량 v ON v.차량번호 = p.차량번호
              JOIN 개인회원 m ON m.회원ID = p.회원ID
              JOIN 운전자 d ON d.회원ID = p.회원ID
              LEFT JOIN (
                  SELECT 게시글번호, SUM(탑승인원수) AS 승인인원
                    FROM 카풀신청
                   WHERE 신청상태 = '승인'
                   GROUP BY 게시글번호
              ) a ON a.게시글번호 = p.게시글번호
            """;

    /** 게시글, 차량, 운전자, 승인 인원을 조합하여 상세 조회. */
    public Optional<CarpoolDetailDto> findCarpoolById(long postId) {
        String sql = CARPOOL_DETAIL_SELECT + " WHERE p.게시글번호 = ?";
        try {
            List<CarpoolDetailDto> results = jdbcTemplate.query(sql, carpoolDetailRowMapper(), postId);
            return results.stream().findAny();
        } catch (DataAccessException e) {
            throw new IllegalStateException("카풀 게시글 상세 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 작성자 ID 조건으로 본인 게시글 조회. */
    public List<CarpoolDetailDto> findCarpoolsByDriverId(String memberId) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        String sql = CARPOOL_DETAIL_SELECT + " WHERE p.회원ID = ? ORDER BY p.출발일시 DESC, p.게시글번호 DESC";
        try {
            return jdbcTemplate.query(sql, carpoolDetailRowMapper(), memberId);
        } catch (DataAccessException e) {
            throw new IllegalStateException("본인 작성 카풀 게시글 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    private RowMapper<CarpoolDetailDto> carpoolDetailRowMapper() {
        return (rs, rowNum) -> {
            Timestamp departureTimestamp = rs.getTimestamp("출발일시");
            return new CarpoolDetailDto(
                    rs.getLong("게시글번호"),
                    rs.getString("출발지역명"),
                    rs.getString("출발상세위치"),
                    rs.getString("도착지역명"),
                    rs.getString("도착상세위치"),
                    departureTimestamp == null ? null : departureTimestamp.toLocalDateTime(),
                    rs.getString("회원ID"),
                    rs.getString("이름"),
                    rs.getString("차량번호"),
                    rs.getString("차종"),
                    rs.getInt("좌석수"),
                    rs.getString("면허인증상태"),
                    rs.getInt("모집인원"),
                    rs.getInt("승인인원"),
                    rs.getInt("잔여좌석"),
                    rs.getInt("비용"),
                    rs.getString("게시상태")
            );
        };
    }

    /** 작성자와 모집중 상태 확인; 이미 승인된 인원보다 적게 모집할 수 없음. JdbcTemplate; 반환값은 변경 건수. */
    public int updateCarpool(
            String memberId,
            long postId,
            String vehiclePlate,
            String departure,
            String departureDetail,
            String destination,
            String destinationDetail,
            LocalDateTime departureTime,
            int capacity,
            int fare
    ) {
        validateCarpoolWriteInput(memberId, vehiclePlate, departure, destination, departureTime, capacity, fare);
        if (postId <= 0) {
            throw new IllegalArgumentException("올바른 게시글 번호가 아닙니다.");
        }

        String normalizedDeparture = departure.strip();
        String normalizedDepartureDetail = normalizeOptionalText(departureDetail);
        String normalizedDestination = destination.strip();
        String normalizedDestinationDetail = normalizeOptionalText(destinationDetail);

        String lockPostSql = """
                SELECT 게시상태
                  FROM 카풀게시글
                 WHERE 게시글번호 = ?
                   AND 회원ID = ?
                   FOR UPDATE
                """;
        String approvedSumSql = """
                SELECT NVL(SUM(탑승인원수), 0)
                  FROM 카풀신청
                 WHERE 게시글번호 = ?
                   AND 신청상태 = '승인'
                """;
        String updateSql = """
                UPDATE 카풀게시글 p
                   SET p.차량번호 = ?,
                       p.출발지역명 = ?,
                       p.출발상세위치 = ?,
                       p.도착지역명 = ?,
                       p.도착상세위치 = ?,
                       p.출발일시 = ?,
                       p.모집인원 = ?,
                       p.비용 = ?
                 WHERE p.게시글번호 = ?
                   AND p.회원ID = ?
                   AND p.게시상태 = '모집중'
                   AND NVL((
                       SELECT SUM(a.탑승인원수)
                         FROM 카풀신청 a
                        WHERE a.게시글번호 = p.게시글번호
                          AND a.신청상태 = '승인'
                   ), 0) <= ?
                """;
        try {
            // SP_신청_승인과 동일하게 게시글 행 잠금을 먼저 획득해 동시 승인과의 교차를 직렬화한다.
            List<String> lockedStatuses = jdbcTemplate.query(
                    lockPostSql,
                    (rs, rowNum) -> rs.getString("게시상태"),
                    postId,
                    memberId
            );
            if (lockedStatuses.isEmpty() || !"모집중".equals(lockedStatuses.get(0))) {
                return 0;
            }
            Integer approvedCount = jdbcTemplate.queryForObject(approvedSumSql, Integer.class, postId);
            if (approvedCount != null && capacity < approvedCount) {
                return 0;
            }
            return jdbcTemplate.update(
                    updateSql,
                    vehiclePlate,
                    normalizedDeparture,
                    new SqlParameterValue(Types.VARCHAR, normalizedDepartureDetail),
                    normalizedDestination,
                    new SqlParameterValue(Types.VARCHAR, normalizedDestinationDetail),
                    new SqlParameterValue(Types.TIMESTAMP, Timestamp.valueOf(departureTime)),
                    capacity,
                    fare,
                    postId,
                    memberId,
                    capacity
            );
        } catch (DataAccessException e) {
            throw translateCarpoolWriteException(e, "카풀 게시글 수정 중 DB 오류가 발생했습니다.");
        }
    }

    /** 작성자·모집중 조건 UPDATE; 마감 트리거 동작. */
    public int updateCarpoolStatus(String memberId, long postId, String status) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        if (postId <= 0) {
            throw new IllegalArgumentException("올바른 게시글 번호가 아닙니다.");
        }
        if (!"마감".equals(status)) {
            throw new IllegalArgumentException("카풀 게시글 상태 변경은 '마감'만 허용됩니다.");
        }

        String sql = """
                UPDATE 카풀게시글
                   SET 게시상태 = '마감'
                 WHERE 게시글번호 = ?
                   AND 회원ID = ?
                   AND 게시상태 = '모집중'
                """;
        try {
            return jdbcTemplate.update(sql, postId, memberId);
        } catch (DataAccessException e) {
            throw new IllegalStateException("카풀 게시글 마감 처리 중 DB 오류가 발생했습니다.", e);
        }
    }
}
