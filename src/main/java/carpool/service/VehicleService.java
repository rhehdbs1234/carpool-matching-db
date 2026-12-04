// VehicleService.java — 담당: 이태윤
package carpool.service;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDateTime;
import java.util.List;
import carpool.repository.*;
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
        Vehicle v = new Vehicle();
        v.setMemberId(memberId);
        v.setPlate(ServiceChecks.required(plate, 20, "차량번호"));
        v.setModel(ServiceChecks.required(model, 30, "차종"));
        calculateMaxSeats(seats);
        v.setSeats(seats);
        v.setColor(ServiceChecks.optional(color, 20, "색상"));
        v.setRegistrationDate(LocalDateTime.now());
        vehicleRepository.insertVehicle(v);
    }

    /** 본인 차량 목록 조회. */
    public List<Vehicle> getVehicles(String memberId) {
        return vehicleRepository.findVehicles(memberId);
    }

    /** 본인 차량 한 건 조회. */
    public Vehicle getVehicle(String memberId, String plate) {
        return vehicleRepository.findVehicleByPlate(memberId, plate)
                .orElseThrow(() -> new IllegalArgumentException("본인 차량을 찾을 수 없습니다."));
    }

    /** 차량 소유자와 좌석수 및 기존 게시글 모집인원 확인 후 수정. */
    @Transactional
    public void updateVehicle(String memberId, String plate, String model, int seats, String color) {
        Vehicle existing = getVehicle(memberId, plate);
        int max = calculateMaxSeats(seats);
        if (seats < existing.getSeats() && vehicleRepository.hasPostsExceedingCapacity(memberId, plate, max))
            throw new IllegalArgumentException("기존 모집중 게시글의 모집인원보다 좌석을 줄일 수 없습니다.");
        int count = vehicleRepository.updateVehicle(memberId, plate, ServiceChecks.required(model, 30, "차종"),
                seats, ServiceChecks.optional(color, 20, "색상"));
        ServiceChecks.changed(count, "차량 수정에 실패했습니다.");
    }

    /** 차량 좌석수에서 운전석 1석을 제외한다. */
    public int calculateMaxSeats(int seats) {
        if (seats < 2 || seats > 15) throw new IllegalArgumentException("차량 좌석수는 2~15석이어야 합니다.");
        return seats - 1;
    }

}
