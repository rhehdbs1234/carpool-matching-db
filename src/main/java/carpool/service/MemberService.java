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
        if (form == null) throw new IllegalArgumentException("회원가입 정보를 입력하세요.");
        String id = ServiceChecks.required(form.memberId(), 20, "회원 ID");
        if (!id.matches("[A-Za-z0-9_\\-]+")) throw new IllegalArgumentException("회원 ID는 영문, 숫자, _, -만 사용할 수 있습니다.");
        String password = form.password();
        if (password == null || password.isBlank() || password.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("비밀번호는 1~72바이트로 입력하세요.");
        if (!form.driver() && !form.rider()) throw new IllegalArgumentException("회원 유형을 하나 이상 선택하세요.");
        if (memberRepository.findMemberById(id).isPresent()) throw new IllegalArgumentException("이미 사용 중인 회원 ID입니다.");
        Member member = new Member();
        member.setMemberId(id);
        member.setName(ServiceChecks.required(form.name(), 20, "이름"));
        member.setBirthDate(ServiceChecks.birthDate(form.birthDate()));
        member.setGender(ServiceChecks.gender(form.gender()));
        member.setPhone(ServiceChecks.phone(form.phone()));
        member.setEmail(ServiceChecks.email(form.email()));
        member.setPostalCode(ServiceChecks.postalCode(form.postalCode()));
        member.setAddress(ServiceChecks.optional(form.address(), 100, "기본주소"));
        member.setAddressDetail(ServiceChecks.optional(form.addressDetail(), 100, "상세주소"));
        member.setPrivacyRetentionYears(ServiceChecks.retention(form.privacyRetentionYears()));
        member.setJoinedAt(LocalDateTime.now());
        Driver driver = null;
        if (form.driver()) {
            driver = new Driver();
            driver.setMemberId(id);
            driver.setLicenseNumber(
                    ServiceChecks.validateLicenseNumber(form.licenseNumber()));
            int years = form.drivingYears() == null ? 0 : form.drivingYears();
            if (years < 0 || years > 99) throw new IllegalArgumentException("운전경력은 0~99년이어야 합니다.");
            driver.setDrivingYears(years);
            driver.setLicenseStatus("미인증");
        }
        member.setPasswordHash(passwordEncoder.encode(password));
        memberRepository.insertMember(member);
        if (driver != null) memberRepository.insertDriver(driver);
        if (form.rider()) {
            Rider rider = new Rider();
            rider.setMemberId(id);
            memberRepository.insertRider(rider);
        }
    }

    /** 회원 ID/비밀번호 확인 및 역할 조회. */
    public Optional<CurrentUser> login(LoginDto form) {
        if (form == null || form.memberId() == null || form.password() == null || form.password().isBlank()
                || form.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) return Optional.empty();
        String id = form.memberId().strip();
        if (id.isEmpty()) return Optional.empty();
        Optional<Member> found = memberRepository.findMemberById(id);
        if (found.isEmpty()) return Optional.empty();
        Member member = found.get();
        String hash = member.getPasswordHash();
        // 평문 샘플 비밀번호는 허용하지 않는다. DB 담당자가 BCrypt로 변경해야 한다.
        if (hash == null || !hash.matches("^\\$2[aby]?\\$[0-9]{2}\\$[./A-Za-z0-9]{53}$")
                || !passwordEncoder.matches(form.password(), hash)) return Optional.empty();
        return Optional.of(new CurrentUser(member.getMemberId(), member.getName(),
                memberRepository.findDriverById(id).isPresent(), memberRepository.existsRider(id)));
    }

    /** 본인 정보 조회. 비밀번호를 제외한 화면용 속성 Map 반환. */
    public Map<String, Object> getMemberInfo(String memberId) {
        Member m = memberRepository.findMemberById(memberId)
                .orElseThrow(() -> new IllegalArgumentException("회원 정보를 찾을 수 없습니다."));
        Map<String, Object> info = new java.util.LinkedHashMap<>();
        info.put("memberId", m.getMemberId());
        info.put("name", m.getName());
        info.put("birthDate", m.getBirthDate());
        info.put("gender", m.getGender());
        info.put("phone", m.getPhone());
        info.put("email", m.getEmail());
        info.put("postalCode", m.getPostalCode());
        info.put("address", m.getAddress());
        info.put("addressDetail", m.getAddressDetail());
        info.put("joinedAt", m.getJoinedAt());
        info.put("privacyRetentionYears", m.getPrivacyRetentionYears());
        return info;
    }

    /** 면허번호를 마스킹한 화면용 Map 반환; 운전자가 아니면 빈 Optional. */
    public Optional<Map<String, Object>> getDriverInfo(String memberId) {
        return memberRepository.findDriverById(memberId).map(d -> {
            Map<String, Object> info = new java.util.LinkedHashMap<>();
            String license = d.getLicenseNumber();
            info.put("maskedLicenseNumber", license == null || license.length() <= 4 ? "****"
                    : "****-" + license.substring(license.length() - 4));
            info.put("licenseStatus", d.getLicenseStatus());
            info.put("drivingYears", d.getDrivingYears() == null ? 0 : d.getDrivingYears());
            return info;
        });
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
        int changed = memberRepository.updateMember(memberId, ServiceChecks.required(name, 20, "이름"),
                ServiceChecks.birthDate(birthDate), ServiceChecks.gender(gender), ServiceChecks.phone(phone),
                ServiceChecks.email(email), ServiceChecks.postalCode(postalCode),
                ServiceChecks.optional(address, 100, "기본주소"), ServiceChecks.optional(addressDetail, 100, "상세주소"),
                ServiceChecks.retention(privacyRetentionYears));
        ServiceChecks.changed(changed, "회원 정보를 수정할 수 없습니다.");
    }

}

/** Service 공통 입력 검증. DB 컬럼 길이와 CHECK 제약에 맞춘다. */
final class ServiceChecks {
    private ServiceChecks() {}
    static String optional(String value, int max, String label) {
        if (value == null || value.isBlank()) return null;
        String s = value.strip();
        if (s.codePointCount(0, s.length()) > max) throw new IllegalArgumentException(label + "은(는) 최대 " + max + "자입니다.");
        return s;
    }
    static String required(String value, int max, String label) {
        String s = optional(value, max, label);
        if (s == null) throw new IllegalArgumentException(label + "을(를) 입력하세요.");
        return s;
    }
    /** 운전면허번호 입력값 검증. */
    static String validateLicenseNumber(String value) {
        String s = required(value, 15, "운전면허번호");
        if (!s.matches("[ -~]+"))
            throw new IllegalArgumentException(
                    "운전면허번호는 영문, 숫자 및 ASCII 문자로 입력하세요.");
        return s;
    }
    static LocalDate birthDate(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now())) throw new IllegalArgumentException("생년월일은 미래 날짜일 수 없습니다.");
        return date;
    }
    static String gender(String value) {
        String s = optional(value, 1, "성별");
        if (s != null && !List.of("남", "여").contains(s)) throw new IllegalArgumentException("성별을 확인하세요.");
        return s;
    }
    static String phone(String value) {
        String s = required(value, 13, "휴대폰번호");
        if (!s.matches("[0-9-]+") || !s.matches(".*[0-9].*")) throw new IllegalArgumentException("휴대폰번호는 숫자와 하이픈으로 입력하세요.");
        return s;
    }
    static String email(String value) {
        String s = optional(value, 50, "이메일");
        if (s != null && (!s.matches("[!-~]+@[!-~]+") || s.chars().filter(c -> c == '@').count() != 1)) throw new IllegalArgumentException("이메일 형식을 확인하세요.");
        return s;
    }
    static String postalCode(String value) {
        String s = optional(value, 5, "우편번호");
        if (s != null && !s.matches("[0-9]{5}")) throw new IllegalArgumentException("우편번호는 숫자 5자리입니다.");
        return s;
    }
    static int retention(Integer value) {
        int n = value == null ? 1 : value;
        if (!List.of(1, 3, 5).contains(n)) throw new IllegalArgumentException("개인정보유효기간은 1·3·5년 중 선택하세요.");
        return n;
    }
    static String status(String value, String... allowed) {
        String s = optional(value, 3, "상태");
        if (s != null && !List.of(allowed).contains(s)) throw new IllegalArgumentException("유효하지 않은 상태입니다.");
        return s;
    }
    static void changed(int count, String message) {
        if (count != 1) throw new IllegalArgumentException(message);
    }
    static void owner(String memberId, CarpoolDetailDto post) {
        if (memberId == null || !memberId.equals(post.memberId())) throw new IllegalArgumentException("본인이 작성한 게시글만 관리할 수 있습니다.");
    }
    static void open(CarpoolDetailDto post) {
        if (!"모집중".equals(post.status())) throw new IllegalArgumentException("모집중인 게시글만 처리할 수 있습니다.");
    }
}
