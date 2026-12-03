// CurrentUser.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 로그인 세션 데이터 */
public record CurrentUser(String memberId, String name, boolean driver, boolean rider) {
}
