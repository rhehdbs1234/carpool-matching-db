// DriverApplicationRow.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 화면 9 접수 신청 목록 1행 */
public record DriverApplicationRow(
        long applicationId,
        String riderName,
        int passengerCount,
        LocalDateTime appliedAt,
        String requestNote,
        String status
) {
}
