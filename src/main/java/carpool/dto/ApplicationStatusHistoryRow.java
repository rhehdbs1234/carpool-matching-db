package carpool.dto;

import java.time.LocalDateTime;

/**
 * 화면 10 두 번째 표(상태 변경 이력)의 1행 DTO.
 * TRG_신청상태_이력에 의해 상태가 실제로 변경된 이력만 담는다.
 */
public record ApplicationStatusHistoryRow(
        long historyId,
        long applicationId,
        String beforeStatus,
        String afterStatus,
        LocalDateTime changedAt
) {
}
