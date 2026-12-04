// ApplicationService.java — 담당: 이태윤
package carpool.service;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDateTime;
import java.util.List;
import carpool.repository.*;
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
        CarpoolDetailDto post = carpoolRepository.findCarpoolById(postId)
                .orElseThrow(() -> new IllegalArgumentException("게시글을 찾을 수 없습니다."));
        ServiceChecks.open(post);
        if (memberId.equals(post.memberId())) throw new IllegalArgumentException("본인 게시글에는 신청할 수 없습니다.");
        if (post.departureTime() == null || !post.departureTime().isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("출발일시가 지난 게시글입니다.");
        if (form == null || form.passengerCount() < 1 || form.passengerCount() > post.remainingSeats())
            throw new IllegalArgumentException("신청 인원이 잔여 좌석을 초과하거나 유효하지 않습니다.");
        String note = ServiceChecks.optional(form.requestNote(), 200, "요청사항");
        return applicationRepository.insertApplication(memberId, postId, new ApplicationRequestDto(form.passengerCount(), note));
    }

    /** 작성자의 게시글에 접수된 신청 목록 조회. */
    public List<DriverApplicationRow> getApplications(String driverId, long postId) {
        requireOwnedPost(driverId, postId);
        return applicationRepository.findApplicationsByPostId(driverId, postId);
    }

    /** 작성자의 게시글 상태 변경 이력 조회. */
    public List<ApplicationStatusHistoryRow> getPostHistories(String driverId, long postId) {
        requireOwnedPost(driverId, postId);
        return applicationRepository.findHistoriesByPostId(driverId, postId);
    }

    /** 운전자가 관리하는 신청의 게시글 번호 확인. */
    public long getApplicationPostId(String driverId, long applicationId) {
        return applicationRepository.findPostIdByApplicationId(driverId, applicationId)
                .orElseThrow(() -> new IllegalArgumentException("관리할 수 있는 신청을 찾을 수 없습니다."));
    }

    /** 승인 프로시저 호출; 결과코드와 메시지 반환. 중복 이력 기록 금지. */
    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.NOT_SUPPORTED)
    public ApprovalResult approveApplication(String driverId, long applicationId) {
        // 프로시저 자체 COMMIT/ROLLBACK이 있으므로 별도 Java 트랜잭션을 열지 않는다.
        getApplicationPostId(driverId, applicationId);
        try {
            ApprovalResult result = applicationRepository.callApproveProcedure(applicationId, driverId);
            if (result == null) throw new IllegalStateException("승인 처리 결과가 없습니다.");
            return result;
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException("신청 승인 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 작성자와 대기 상태를 검사해 거절 처리. */
    @Transactional
    public void rejectApplication(String driverId, long applicationId) {
        long postId = getApplicationPostId(driverId, applicationId);
        ServiceChecks.open(requireOwnedPost(driverId, postId));
        ServiceChecks.changed(applicationRepository.updateApplicationStatus(driverId, applicationId, "거절"),
                "대기 중인 신청만 거절할 수 있습니다.");
    }

    /** 빈 검색 조건으로 본인 신청 결과와 이력을 조회. */
    public ApplicationHistoryResult getMyApplications(String memberId) {
        return getHistory(memberId, new ApplicationHistorySearchCondition(null, null, null, null));
    }

    /** 기존 CarpoolRepository.findHistory 호출; 로그인 ID 기준. */
    public ApplicationHistoryResult getHistory(String memberId, ApplicationHistorySearchCondition condition) {
        if (condition == null) condition = new ApplicationHistorySearchCondition(null, null, null, null);
        ApplicationHistorySearchCondition normalized = new ApplicationHistorySearchCondition(
                ServiceChecks.optional(condition.departure(), 30, "출발지"),
                ServiceChecks.optional(condition.destination(), 30, "도착지"), condition.applicationDate(),
                ServiceChecks.status(condition.status(), "대기", "승인", "거절"));
        try {
            ApplicationHistoryResult result = carpoolRepository.findHistory(memberId, normalized);
            if (result == null) return new ApplicationHistoryResult(List.of(), List.of());
            return new ApplicationHistoryResult(result.applications() == null ? List.of() : result.applications(),
                    result.statusHistories() == null ? List.of() : result.statusHistories());
        } catch (java.sql.SQLException e) {
            throw new IllegalStateException("신청 이력 조회 중 DB 오류가 발생했습니다.", e);
        }
    }


    private CarpoolDetailDto requireOwnedPost(String driverId, long postId) {
        CarpoolDetailDto post = carpoolRepository.findCarpoolById(postId)
                .orElseThrow(() -> new IllegalArgumentException("게시글을 찾을 수 없습니다."));
        ServiceChecks.owner(driverId, post);
        return post;
    }

}
