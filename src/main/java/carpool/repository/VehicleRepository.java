// VehicleRepository.java — 담당: 여윤성
package carpool.repository;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import java.sql.SQLException;
import java.sql.Timestamp;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/** DB 접근. SpringConfig에서 Bean 등록. */
public class VehicleRepository {
    private final JdbcTemplate jdbcTemplate;

    public VehicleRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 차량 등록 (JdbcTemplate). */
    public void insertVehicle(Vehicle vehicle) {
        throw new UnsupportedOperationException("TODO(여윤성): insertVehicle 구현 필요");
    }

    /** 소유자 조건의 차량 목록 조회. */
    public List<Vehicle> findVehicles(String memberId) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }

        String sql = """
                SELECT 차량번호, 차종, 좌석수, 색상, 등록일자, 회원ID
                  FROM 차량
                 WHERE 회원ID = ?
                 ORDER BY 차량번호
                """;
        try {
            return jdbcTemplate.query(sql, vehicleRowMapper(), memberId);
        } catch (DataAccessException e) {
            throw new IllegalStateException("차량 목록 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 소유자와 차량번호 조건으로 조회. */
    public Optional<Vehicle> findVehicleByPlate(String memberId, String plate) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        if (plate == null || plate.isBlank()) {
            return Optional.empty();
        }

        String sql = """
                SELECT 차량번호, 차종, 좌석수, 색상, 등록일자, 회원ID
                  FROM 차량
                 WHERE 회원ID = ?
                   AND 차량번호 = ?
                """;
        try {
            List<Vehicle> result = jdbcTemplate.query(sql, vehicleRowMapper(), memberId, plate);
            return result.stream().findAny();
        } catch (DataAccessException e) {
            throw new IllegalStateException("차량 정보 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    private RowMapper<Vehicle> vehicleRowMapper() {
        return (rs, rowNum) -> {
            Vehicle vehicle = new Vehicle();
            vehicle.setPlate(rs.getString("차량번호"));
            vehicle.setModel(rs.getString("차종"));
            vehicle.setSeats(rs.getInt("좌석수"));
            vehicle.setColor(rs.getString("색상"));
            Timestamp registeredAt = rs.getTimestamp("등록일자");
            if (registeredAt != null) {
                vehicle.setRegistrationDate(registeredAt.toLocalDateTime());
            }
            vehicle.setMemberId(rs.getString("회원ID"));
            return vehicle;
        };
    }

    /** 차량 소유자와 좌석수 및 기존 게시글 모집인원 확인 후 수정. JdbcTemplate; 반환값은 변경 건수. */
    public int updateVehicle(String memberId, String plate, String model, int seats, String color) {
        throw new UnsupportedOperationException("TODO(여윤성): updateVehicle 구현 필요");
    }

    /** 차량 변경 시 좌석수를 초과하는 기존 모집 게시글 여부 확인. */
    public boolean hasPostsExceedingCapacity(String memberId, String plate, int maxCapacity) {
        throw new UnsupportedOperationException("TODO(여윤성): hasPostsExceedingCapacity 구현 필요");
    }

}
