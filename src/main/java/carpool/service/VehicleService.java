// VehicleService.java — 담당: 이태윤
package carpool.service;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import carpool.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/** 업무 로직 및 검증. SpringConfig에서 Bean 등록. */
public class VehicleService {
    private final VehicleRepository vehicleRepository;

    public VehicleService(VehicleRepository vehicleRepository) {
        this.vehicleRepository = vehicleRepository;
    }

    /** 본인 차량 등록. 좌석수 2~15 확인. */
    @Transactional
    public void registerVehicle(String memberId, String plate, String model, int seats, String color) {
        throw new UnsupportedOperationException("TODO(이태윤): registerVehicle 구현 필요");
    }

    /** 본인 차량 목록 조회. */
    public List<Vehicle> getVehicles(String memberId) {
        throw new UnsupportedOperationException("TODO(이태윤): getVehicles 구현 필요");
    }

    /** 본인 차량 한 건 조회. */
    public Vehicle getVehicle(String memberId, String plate) {
        throw new UnsupportedOperationException("TODO(이태윤): getVehicle 구현 필요");
    }

    /** 차량 소유자와 좌석수 및 기존 게시글 모집인원 확인 후 수정. */
    @Transactional
    public void updateVehicle(String memberId, String plate, String model, int seats, String color) {
        throw new UnsupportedOperationException("TODO(이태윤): updateVehicle 구현 필요");
    }

    /** 차량 좌석수에서 운전석 1석을 제외한다. */
    public int calculateMaxSeats(int seats) {
        throw new UnsupportedOperationException("TODO(이태윤): calculateMaxSeats 구현 필요");
    }

}
