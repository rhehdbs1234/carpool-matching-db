package carpool.repository;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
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
}
