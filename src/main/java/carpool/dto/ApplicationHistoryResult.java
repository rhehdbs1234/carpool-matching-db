// ApplicationHistoryResult.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 화면 10 신청 결과·이력 통합 (기존 브랜치 규격) */
public record ApplicationHistoryResult(
        List<ApplicationResultRow> applications,
        List<ApplicationStatusHistoryRow> statusHistories
) {
    // TODO: compact constructor에서 null 목록을 빈 목록으로 정규화.
    /** 두 목록이 비어 있는 결과를 반환한다. */
    public static ApplicationHistoryResult empty() {
        throw new UnsupportedOperationException("TODO(여윤성): empty 구현 필요");
    }
}
