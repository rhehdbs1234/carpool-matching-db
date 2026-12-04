// CarpoolService.java — 담당: 이태윤
package carpool.service;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import carpool.repository.*;
import org.springframework.transaction.annotation.Transactional;

/** 업무 로직 및 검증. SpringConfig에서 Bean 등록. */
public class CarpoolService {
    private final CarpoolRepository carpoolRepository;
    private final VehicleRepository vehicleRepository;

    public CarpoolService(CarpoolRepository carpoolRepository, VehicleRepository vehicleRepository) {
        this.carpoolRepository = carpoolRepository;
        this.vehicleRepository = vehicleRepository;
    }

    /** 본인 차량·모집인원·출발일시·비용 검사 후 게시글 등록. */
    @Transactional
    public long createCarpool(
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
        vehiclePlate = ServiceChecks.required(vehiclePlate, 20, "차량번호");
        validatePost(memberId, vehiclePlate, departureTime, capacity, fare);
        return carpoolRepository.insertCarpool(memberId, vehiclePlate,
                ServiceChecks.required(departure, 30, "출발지"), ServiceChecks.optional(departureDetail, 100, "출발 상세위치"),
                ServiceChecks.required(destination, 30, "도착지"), ServiceChecks.optional(destinationDetail, 100, "도착 상세위치"),
                departureTime, capacity, fare);
    }

    /** 작성자와 모집중 상태 확인; 이미 승인된 인원보다 적게 모집할 수 없음. */
    @Transactional
    public void updateCarpool(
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
        CarpoolDetailDto post = getCarpoolDetail(postId);
        ServiceChecks.owner(memberId, post);
        ServiceChecks.open(post);
        vehiclePlate = ServiceChecks.required(vehiclePlate, 20, "차량번호");
        validatePost(memberId, vehiclePlate, departureTime, capacity, fare);
        if (capacity < post.approvedCount()) throw new IllegalArgumentException("모집인원은 이미 승인된 인원보다 적을 수 없습니다.");
        int count = carpoolRepository.updateCarpool(memberId, postId, vehiclePlate,
                ServiceChecks.required(departure, 30, "출발지"), ServiceChecks.optional(departureDetail, 100, "출발 상세위치"),
                ServiceChecks.required(destination, 30, "도착지"), ServiceChecks.optional(destinationDetail, 100, "도착 상세위치"),
                departureTime, capacity, fare);
        ServiceChecks.changed(count, "게시글 수정에 실패했습니다. 상태를 다시 확인하세요.");
        // 수정으로 잔여석이 0이 된 경우 마감하여 대기 신청을 DB 트리거로 처리한다.
        CarpoolDetailDto updated = getCarpoolDetail(postId);
        if ("모집중".equals(updated.status()) && updated.remainingSeats() == 0) {
            ServiceChecks.changed(carpoolRepository.updateCarpoolStatus(memberId, postId, "마감"), "게시글 마감에 실패했습니다.");
        }
    }

    /** 기존 findCarpools 호출; 검색 조건이 없으면 해당 조건 생략. */
    public List<CarpoolRepository.SearchResult> searchCarpools(
            String departure,
            String destination,
            LocalDate departureDate,
            String status
    ) {
        try {
            return carpoolRepository.findCarpools(ServiceChecks.optional(departure, 30, "출발지"),
                    ServiceChecks.optional(destination, 30, "도착지"), departureDate,
                    ServiceChecks.status(status, "모집중", "마감"));
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException("카풀 검색 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 게시글 상세 및 승인/잔여 인원 계산 결과 조회. */
    public CarpoolDetailDto getCarpoolDetail(long postId) {
        return carpoolRepository.findCarpoolById(postId)
                .orElseThrow(() -> new IllegalArgumentException("게시글을 찾을 수 없습니다."));
    }

    /** 작성자 본인 게시글 목록 조회. */
    public List<CarpoolDetailDto> getMyCarpools(String memberId) {
        return carpoolRepository.findCarpoolsByDriverId(memberId);
    }

    /** 작성자 확인 후 마감; DB 트리거가 자동 거절과 이력을 처리. */
    @Transactional
    public void closeCarpool(String memberId, long postId) {
        CarpoolDetailDto post = getCarpoolDetail(postId);
        ServiceChecks.owner(memberId, post);
        ServiceChecks.open(post);
        ServiceChecks.changed(carpoolRepository.updateCarpoolStatus(memberId, postId, "마감"), "게시글 마감에 실패했습니다.");
    }


    /** 차량 소유권, 모집 인원, 시간, 비용 검증. */
    private void validatePost(String memberId, String vehiclePlate, LocalDateTime departureTime, int capacity, int fare) {
        String plate = ServiceChecks.required(vehiclePlate, 20, "차량번호");
        Vehicle vehicle = vehicleRepository.findVehicleByPlate(memberId, plate)
                .orElseThrow(() -> new IllegalArgumentException("본인 차량만 선택할 수 있습니다."));
        if (capacity < 1 || capacity > vehicle.getSeats() - 1)
            throw new IllegalArgumentException("모집인원은 1~" + (vehicle.getSeats() - 1) + "명이어야 합니다.");
        if (departureTime == null || !departureTime.isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("출발일시는 현재 이후로 지정하세요.");
        if (fare < 0 || fare > 9_999_999) throw new IllegalArgumentException("비용은 0~9,999,999원이어야 합니다.");
    }

}
