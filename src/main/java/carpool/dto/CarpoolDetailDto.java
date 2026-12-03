// CarpoolDetailDto.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 카풀 상세·본인 게시글 조회 */
public record CarpoolDetailDto(
        long postId,
        String departure,
        String departureDetail,
        String destination,
        String destinationDetail,
        LocalDateTime departureTime,
        String memberId,
        String driverName,
        String vehiclePlate,
        String vehicleModel,
        int vehicleSeats,
        String licenseStatus,
        int capacity,
        int approvedCount,
        int remainingSeats,
        int fare,
        String status
) {
}
