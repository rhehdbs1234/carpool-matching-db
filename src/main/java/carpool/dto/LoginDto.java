// LoginDto.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 로그인 요청 */
public record LoginDto(String memberId, String password) {
}
