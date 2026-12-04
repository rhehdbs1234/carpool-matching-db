// ApplicationRepository.java — 담당: 여윤성
package carpool.repository;

import carpool.domain.*;
import carpool.dto.*;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.SqlParameterValue;

/** DB 접근. SpringConfig에서 Bean 등록. */
public class ApplicationRepository {
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public ApplicationRepository(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 신청번호_SEQ로 대기 신청 INSERT (JdbcTemplate). */
    public long insertApplication(String memberId, long postId, ApplicationRequestDto form) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        if (postId <= 0) {
            throw new IllegalArgumentException("올바른 게시글 번호가 아닙니다.");
        }
        if (form == null) {
            throw new IllegalArgumentException("신청 정보는 필수입니다.");
        }
        int passengerCount = form.passengerCount();
        if (passengerCount < 1) {
            throw new IllegalArgumentException("탑승 인원수는 1명 이상이어야 합니다.");
        }
        String rawNote = form.requestNote();
        String requestNote = (rawNote == null || rawNote.isBlank()) ? null : rawNote.strip();

        String nextIdSql = "SELECT 신청번호_SEQ.NEXTVAL FROM DUAL";
        String insertSql = """
                INSERT INTO 카풀신청 (신청번호, 신청일시, 신청상태, 탑승인원수, 요청사항, 회원ID, 게시글번호)
                VALUES (?, SYSDATE, '대기', ?, ?, ?, ?)
                """;
        try {
            Long applicationId = jdbcTemplate.queryForObject(nextIdSql, Long.class);
            if (applicationId == null) {
                throw new IllegalStateException("신청번호 생성에 실패했습니다.");
            }
            int inserted = jdbcTemplate.update(
                    insertSql,
                    applicationId,
                    passengerCount,
                    new SqlParameterValue(Types.VARCHAR, requestNote),
                    memberId,
                    postId
            );
            if (inserted != 1) {
                throw new IllegalStateException("카풀 신청 등록에 실패했습니다.");
            }
            return applicationId;
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("탑승자, 게시글 또는 탑승 인원수 정보가 올바르지 않습니다.", e);
        } catch (DataAccessException e) {
            if (e.getCause() instanceof SQLException sqlEx) {
                if (sqlEx.getErrorCode() == 20021) {
                    throw new IllegalArgumentException("마감된 게시글에는 신청할 수 없습니다.", e);
                }
                if (sqlEx.getErrorCode() == 20022) {
                    throw new IllegalArgumentException("존재하지 않는 게시글입니다.", e);
                }
            }
            throw new IllegalStateException("카풀 신청 등록 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 작성자의 접수 신청 목록 조회. */
    public List<DriverApplicationRow> findApplicationsByPostId(String driverId, long postId) {
        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("로그인한 운전자ID는 필수입니다.");
        }
        if (postId <= 0) {
            return List.of();
        }

        String sql = """
                SELECT a.신청번호, m.이름, a.탑승인원수, a.신청일시, a.요청사항, a.신청상태
                  FROM 카풀신청 a
                  JOIN 카풀게시글 p ON p.게시글번호 = a.게시글번호
                  JOIN 개인회원 m ON m.회원ID = a.회원ID
                 WHERE p.게시글번호 = ?
                   AND p.회원ID = ?
                 ORDER BY a.신청일시 ASC, a.신청번호 ASC
                """;
        try {
            return jdbcTemplate.query(
                    sql,
                    (rs, rowNum) -> {
                        Timestamp appliedAt = rs.getTimestamp("신청일시");
                        return new DriverApplicationRow(
                                rs.getLong("신청번호"),
                                rs.getString("이름"),
                                rs.getInt("탑승인원수"),
                                appliedAt == null ? null : appliedAt.toLocalDateTime(),
                                rs.getString("요청사항"),
                                rs.getString("신청상태")
                        );
                    },
                    postId,
                    driverId
            );
        } catch (DataAccessException e) {
            throw new IllegalStateException("접수 신청 목록 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 작성자의 접수 신청 이력 조회. */
    public List<ApplicationStatusHistoryRow> findHistoriesByPostId(String driverId, long postId) {
        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("로그인한 운전자ID는 필수입니다.");
        }
        if (postId <= 0) {
            return List.of();
        }

        String sql = """
                SELECT h.신청이력번호, h.신청번호, h.변경전상태, h.변경후상태, h.변경일시
                  FROM 신청상태이력 h
                  JOIN 카풀신청 a ON a.신청번호 = h.신청번호
                  JOIN 카풀게시글 p ON p.게시글번호 = a.게시글번호
                 WHERE p.게시글번호 = ?
                   AND p.회원ID = ?
                 ORDER BY h.변경일시 ASC, h.신청이력번호 ASC
                """;
        try {
            return jdbcTemplate.query(
                    sql,
                    (rs, rowNum) -> {
                        Timestamp changedAt = rs.getTimestamp("변경일시");
                        return new ApplicationStatusHistoryRow(
                                rs.getLong("신청이력번호"),
                                rs.getLong("신청번호"),
                                rs.getString("변경전상태"),
                                rs.getString("변경후상태"),
                                changedAt == null ? null : changedAt.toLocalDateTime()
                        );
                    },
                    postId,
                    driverId
            );
        } catch (DataAccessException e) {
            throw new IllegalStateException("접수 신청 이력 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 신청이 본인 게시글 소속인지 확인하고 게시글번호 조회. */
    public Optional<Long> findPostIdByApplicationId(String driverId, long applicationId) {
        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("로그인한 운전자ID는 필수입니다.");
        }
        if (applicationId <= 0) {
            return Optional.empty();
        }

        String sql = """
                SELECT a.게시글번호
                  FROM 카풀신청 a
                  JOIN 카풀게시글 p ON p.게시글번호 = a.게시글번호
                 WHERE a.신청번호 = ?
                   AND p.회원ID = ?
                """;
        try {
            List<Long> result = jdbcTemplate.query(
                    sql,
                    (rs, rowNum) -> rs.getLong("게시글번호"),
                    applicationId,
                    driverId
            );
            return result.stream().findAny();
        } catch (DataAccessException e) {
            throw new IllegalStateException("신청 게시글 번호 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 작성자 및 대기 상태 조건 UPDATE (JdbcTemplate). */
    public int updateApplicationStatus(String driverId, long applicationId, String status) {
        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("로그인한 운전자ID는 필수입니다.");
        }
        if (applicationId <= 0) {
            throw new IllegalArgumentException("올바른 신청 번호가 아닙니다.");
        }
        if (!"거절".equals(status)) {
            throw new IllegalArgumentException("신청 상태 직접 변경은 '거절'만 허용됩니다.");
        }

        String sql = """
                UPDATE 카풀신청 a
                   SET a.신청상태 = '거절'
                 WHERE a.신청번호 = ?
                   AND a.신청상태 = '대기'
                   AND EXISTS (
                       SELECT 1
                         FROM 카풀게시글 p
                        WHERE p.게시글번호 = a.게시글번호
                          AND p.회원ID = ?
                          AND p.게시상태 = '모집중'
                   )
                """;
        try {
            return jdbcTemplate.update(sql, applicationId, driverId);
        } catch (DataAccessException e) {
            throw new IllegalStateException("카풀 신청 거절 처리 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** CallableStatement: SP_신청_승인(신청번호 IN, 운전자ID IN, 코드 OUT, 메시지 OUT). 자체 COMMIT/ROLLBACK 유지. */
    public ApprovalResult callApproveProcedure(long applicationId, String driverId) throws SQLException {
        if (driverId == null || driverId.isBlank()) {
            throw new IllegalArgumentException("로그인한 운전자ID는 필수입니다.");
        }
        String sql = "{call SP_신청_승인(?, ?, ?, ?)}";

        try (Connection connection = dataSource.getConnection();
             CallableStatement statement = connection.prepareCall(sql)) {
            statement.setLong(1, applicationId);
            statement.setString(2, driverId);
            statement.registerOutParameter(3, Types.INTEGER);
            statement.registerOutParameter(4, Types.VARCHAR);
            statement.execute();
            return new ApprovalResult(statement.getInt(3), statement.getString(4));
        }
    }

}
