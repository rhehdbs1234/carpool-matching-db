// ApplicationStatusHistoryRow.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 화면 10 변경 이력 1행 (기존 브랜치 규격) */
public record ApplicationStatusHistoryRow(
        long historyId,
        long applicationId,
        String beforeStatus,
        String afterStatus,
        LocalDateTime changedAt
) {
}
