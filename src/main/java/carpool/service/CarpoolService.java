// CarpoolService.java — 담당: 이태윤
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
        throw new UnsupportedOperationException("TODO(이태윤): createCarpool 구현 필요");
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
        throw new UnsupportedOperationException("TODO(이태윤): updateCarpool 구현 필요");
    }

    /** 기존 findCarpools 호출; 검색 조건이 없으면 해당 조건 생략. */
    public List<CarpoolRepository.SearchResult> searchCarpools(
            String departure,
            String destination,
            LocalDate departureDate,
            String status
    ) {
        throw new UnsupportedOperationException("TODO(이태윤): searchCarpools 구현 필요");
    }

    /** 게시글 상세 및 승인/잔여 인원 계산 결과 조회. */
    public CarpoolDetailDto getCarpoolDetail(long postId) {
        throw new UnsupportedOperationException("TODO(이태윤): getCarpoolDetail 구현 필요");
    }

    /** 작성자 본인 게시글 목록 조회. */
    public List<CarpoolDetailDto> getMyCarpools(String memberId) {
        throw new UnsupportedOperationException("TODO(이태윤): getMyCarpools 구현 필요");
    }

    /** 작성자 확인 후 마감; DB 트리거가 자동 거절과 이력을 처리. */
    @Transactional
    public void closeCarpool(String memberId, long postId) {
        throw new UnsupportedOperationException("TODO(이태윤): closeCarpool 구현 필요");
    }

}
