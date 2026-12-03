// SignupDto.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 회원가입 요청 */
public record SignupDto(
        String memberId,
        String password,
        String name,
        LocalDate birthDate,
        String gender,
        String phone,
        String email,
        String postalCode,
        String address,
        String addressDetail,
        Integer privacyRetentionYears,
        boolean driver,
        boolean rider,
        String licenseNumber,
        Integer drivingYears
) {
}
