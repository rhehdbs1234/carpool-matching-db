package carpool.dto;

import java.util.List;

/**
 * 화면 10 전체 조회 결과 DTO.
 * 신청 결과 목록과 상태 변경 이력 목록을 분리해 담아,
 * 이력이 없는 '대기' 신청은 applications에 포함하고 statusHistories는 빈 목록으로 표현할 수 있다.
 */
public record ApplicationHistoryResult(
        List<ApplicationResultRow> applications,
        List<ApplicationStatusHistoryRow> statusHistories
) {
    public ApplicationHistoryResult {
        applications = applications == null ? List.of() : List.copyOf(applications);
        statusHistories = statusHistories == null ? List.of() : List.copyOf(statusHistories);
    }

    public static ApplicationHistoryResult empty() {
        return new ApplicationHistoryResult(List.of(), List.of());
    }
}
