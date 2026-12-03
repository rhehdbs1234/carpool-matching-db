package carpool.repository;

import carpool.dto.ApplicationHistoryResult;
import carpool.dto.ApplicationHistorySearchCondition;
import carpool.dto.ApplicationResultRow;
import carpool.dto.ApplicationStatusHistoryRow;
import carpool.dto.ApprovalResult;
import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;

public class CarpoolRepository {
    private final DataSource dataSource;

    public CarpoolRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public record SearchResult(long postId, String departure, String destination,
                               LocalDateTime departureTime, String vehicleModel,
                               int fare, int remainingSeats, String status) {}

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
