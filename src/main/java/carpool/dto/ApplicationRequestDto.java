// ApplicationRequestDto.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 카풀 신청 요청 */
public record ApplicationRequestDto(int passengerCount, String requestNote) {
}
