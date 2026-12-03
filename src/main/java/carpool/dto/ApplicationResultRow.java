package carpool.dto;

import java.time.LocalDateTime;

/**
 * 화면 10 첫 번째 표(내 카풀 신청 결과)의 1행 DTO.
 * 상태 변경 이력이 아직 없는 '대기' 신청도 그대로 표현한다.
 */
public record ApplicationResultRow(
        long applicationId,
        String departure,
        String destination,
        int passengerCount,
        LocalDateTime appliedAt,
        String status
) {
    public String route() {
        String from = departure == null ? "" : departure;
        String to = destination == null ? "" : destination;
        return from + " → " + to;
    }
}
