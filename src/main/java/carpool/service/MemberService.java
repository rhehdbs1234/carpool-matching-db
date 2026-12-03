// MemberService.java — 담당: 이태윤
package carpool.service;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import carpool.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

/** 업무 로직 및 검증. SpringConfig에서 Bean 등록. */
public class MemberService {
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;

    public MemberService(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        this.memberRepository = memberRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** 입력 검증 및 회원·역할 등록. 비밀번호 BCrypt 해시 저장; 하나의 트랜잭션. */
    @Transactional
    public void registerMember(SignupDto form) {
        throw new UnsupportedOperationException("TODO(이태윤): registerMember 구현 필요");
    }

    /** 회원 ID/비밀번호 확인 및 역할 조회. */
    public Optional<CurrentUser> login(LoginDto form) {
        throw new UnsupportedOperationException("TODO(이태윤): login 구현 필요");
    }

    /** 본인 정보 조회. 비밀번호를 제외한 화면용 속성 Map 반환. */
    public Map<String, Object> getMemberInfo(String memberId) {
        throw new UnsupportedOperationException("TODO(이태윤): getMemberInfo 구현 필요");
    }

    /** 면허번호를 마스킹한 화면용 Map 반환; 운전자가 아니면 빈 Optional. */
    public Optional<Map<String, Object>> getDriverInfo(String memberId) {
        throw new UnsupportedOperationException("TODO(이태윤): getDriverInfo 구현 필요");
    }

    /** 본인 정보 수정. 회원ID·비밀번호·가입일 변경 금지. */
    @Transactional
    public void updateMember(
            String memberId,
            String name,
            LocalDate birthDate,
            String gender,
            String phone,
            String email,
            String postalCode,
            String address,
            String addressDetail,
            Integer privacyRetentionYears
    ) {
        throw new UnsupportedOperationException("TODO(이태윤): updateMember 구현 필요");
    }

}
