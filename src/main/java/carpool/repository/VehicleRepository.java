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
import org.springframework.jdbc.core.JdbcTemplate;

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
        throw new UnsupportedOperationException("TODO(여윤성): findVehicles 구현 필요");
    }

    /** 소유자와 차량번호 조건으로 조회. */
    public Optional<Vehicle> findVehicleByPlate(String memberId, String plate) {
        throw new UnsupportedOperationException("TODO(여윤성): findVehicleByPlate 구현 필요");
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
