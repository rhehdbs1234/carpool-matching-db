// ApplicationService.java — 담당: 이태윤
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
public class ApplicationService {
    private final ApplicationRepository applicationRepository;
    private final CarpoolRepository carpoolRepository;

    public ApplicationService(ApplicationRepository applicationRepository, CarpoolRepository carpoolRepository) {
        this.applicationRepository = applicationRepository;
        this.carpoolRepository = carpoolRepository;
    }

    /** 탑승자·모집 상태·인원 확인 후 대기 신청 등록. */
    @Transactional
    public long applyCarpool(String memberId, long postId, ApplicationRequestDto form) {
        throw new UnsupportedOperationException("TODO(이태윤): applyCarpool 구현 필요");
    }

    /** 작성자의 게시글에 접수된 신청 목록 조회. */
    public List<DriverApplicationRow> getApplications(String driverId, long postId) {
        throw new UnsupportedOperationException("TODO(이태윤): getApplications 구현 필요");
    }

    /** 작성자의 게시글 상태 변경 이력 조회. */
    public List<ApplicationStatusHistoryRow> getPostHistories(String driverId, long postId) {
        throw new UnsupportedOperationException("TODO(이태윤): getPostHistories 구현 필요");
    }

    /** 운전자가 관리하는 신청의 게시글 번호 확인. */
    public long getApplicationPostId(String driverId, long applicationId) {
        throw new UnsupportedOperationException("TODO(이태윤): getApplicationPostId 구현 필요");
    }

    /** 승인 프로시저 호출; 결과코드와 메시지 반환. 중복 이력 기록 금지. */
    public ApprovalResult approveApplication(String driverId, long applicationId) {
        throw new UnsupportedOperationException("TODO(이태윤): approveApplication 구현 필요");
    }

    /** 작성자와 대기 상태를 검사해 거절 처리. */
    @Transactional
    public void rejectApplication(String driverId, long applicationId) {
        throw new UnsupportedOperationException("TODO(이태윤): rejectApplication 구현 필요");
    }

    /** 빈 검색 조건으로 본인 신청 결과와 이력을 조회. */
    public ApplicationHistoryResult getMyApplications(String memberId) {
        throw new UnsupportedOperationException("TODO(이태윤): getMyApplications 구현 필요");
    }

    /** 기존 CarpoolRepository.findHistory 호출; 로그인 ID 기준. */
    public ApplicationHistoryResult getHistory(String memberId, ApplicationHistorySearchCondition condition) {
        throw new UnsupportedOperationException("TODO(이태윤): getHistory 구현 필요");
    }

}
