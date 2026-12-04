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
import java.sql.Types;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SqlParameterValue;

/** DB 접근. SpringConfig에서 Bean 등록. */
public class VehicleRepository {
    private final JdbcTemplate jdbcTemplate;

    public VehicleRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 차량 등록 (JdbcTemplate). */
    public void insertVehicle(Vehicle vehicle) {
        if (vehicle == null) {
            throw new IllegalArgumentException("차량 정보는 필수입니다.");
        }
        String memberId = vehicle.getMemberId();
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        String plate = vehicle.getPlate();
        if (plate == null || plate.isBlank()) {
            throw new IllegalArgumentException("차량번호는 필수입니다.");
        }
        String model = vehicle.getModel();
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("차종은 필수입니다.");
        }
        int seats = vehicle.getSeats();
        if (seats < 2 || seats > 15) {
            throw new IllegalArgumentException("차량 좌석수는 2~15석이어야 합니다.");
        }
        String normalizedModel = model.strip();
        String normalizedColor = normalizeOptionalText(vehicle.getColor());
        LocalDateTime registrationDate = vehicle.getRegistrationDate();
        Timestamp registrationTimestamp = registrationDate == null ? null : Timestamp.valueOf(registrationDate);

        String sql = """
                INSERT INTO 차량 (차량번호, 차종, 좌석수, 색상, 등록일자, 회원ID)
                VALUES (?, ?, ?, ?, NVL(?, SYSDATE), ?)
                """;
        try {
            int inserted = jdbcTemplate.update(
                    sql,
                    plate,
                    normalizedModel,
                    seats,
                    new SqlParameterValue(Types.VARCHAR, normalizedColor),
                    new SqlParameterValue(Types.TIMESTAMP, registrationTimestamp),
                    memberId
            );
            if (inserted != 1) {
                throw new IllegalStateException("차량 등록에 실패했습니다.");
            }
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("이미 등록된 차량번호이거나 차량·운전자 정보가 올바르지 않습니다.", e);
        } catch (DataAccessException e) {
            throw new IllegalStateException("차량 등록 중 DB 오류가 발생했습니다.", e);
        }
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
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        if (plate == null || plate.isBlank()) {
            throw new IllegalArgumentException("차량번호는 필수입니다.");
        }
        if (model == null || model.isBlank()) {
            throw new IllegalArgumentException("차종은 필수입니다.");
        }
        if (seats < 2 || seats > 15) {
            throw new IllegalArgumentException("차량 좌석수는 2~15석이어야 합니다.");
        }
        String normalizedModel = model.strip();
        String normalizedColor = normalizeOptionalText(color);
        int maxCapacity = seats - 1;

        String sql = """
                UPDATE 차량 v
                   SET v.차종 = ?,
                       v.좌석수 = ?,
                       v.색상 = ?
                 WHERE v.회원ID = ?
                   AND v.차량번호 = ?
                   AND NOT EXISTS (
                       SELECT 1
                         FROM 카풀게시글 p
                        WHERE p.회원ID = v.회원ID
                          AND p.차량번호 = v.차량번호
                          AND p.게시상태 = '모집중'
                          AND p.모집인원 > ?
                   )
                """;
        try {
            return jdbcTemplate.update(
                    sql,
                    normalizedModel,
                    seats,
                    new SqlParameterValue(Types.VARCHAR, normalizedColor),
                    memberId,
                    plate,
                    maxCapacity
            );
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("차량 수정 입력값이 허용 범위를 벗어났습니다.", e);
        } catch (DataAccessException e) {
            throw new IllegalStateException("차량 수정 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 차량 변경 시 좌석수를 초과하는 기존 모집 게시글 여부 확인. */
    public boolean hasPostsExceedingCapacity(String memberId, String plate, int maxCapacity) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("로그인한 회원ID는 필수입니다.");
        }
        if (plate == null || plate.isBlank()) {
            return false;
        }
        if (maxCapacity < 0) {
            throw new IllegalArgumentException("최대 모집 인원은 0명 이상이어야 합니다.");
        }

        String sql = """
                SELECT COUNT(*)
                  FROM 카풀게시글
                 WHERE 회원ID = ?
                   AND 차량번호 = ?
                   AND 게시상태 = '모집중'
                   AND 모집인원 > ?
                """;
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, memberId, plate, maxCapacity);
            return count != null && count > 0;
        } catch (DataAccessException e) {
            throw new IllegalStateException("차량 사용 게시글 확인 중 DB 오류가 발생했습니다.", e);
        }
    }

    private static String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }

}
