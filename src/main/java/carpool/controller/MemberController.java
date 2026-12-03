// MemberController.java — 담당: 이태윤
package carpool.controller;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import carpool.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 요청 매핑 및 Model/redirect 응답. 세션 currentUser에서 권한 확인; message/error 전달. */
@Controller
@Profile("db")
public class MemberController {
    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    /** 로그인 화면을 표시. 반환 화면: login. */
    @GetMapping("/members/login")
    public String loginForm() {
        throw new UnsupportedOperationException("TODO(이태윤): loginForm 구현 필요");
    }

    /** 회원가입 화면 표시. 반환 화면: signup. */
    @GetMapping("/members/signup")
    public String signupForm() {
        throw new UnsupportedOperationException("TODO(이태윤): signupForm 구현 필요");
    }

    /** 입력 검증 및 회원·역할 등록. 비밀번호 BCrypt 해시 저장; 하나의 트랜잭션. 반환 화면: redirect:/members/login. */
    @PostMapping("/members/signup")
    public String registerMember(@ModelAttribute SignupDto form, RedirectAttributes ra) {
        throw new UnsupportedOperationException("TODO(이태윤): registerMember 구현 필요");
    }

    /** 회원 ID/비밀번호 확인 및 역할 조회. 반환 화면: redirect:/carpools. */
    @PostMapping("/members/login")
    public String login(@ModelAttribute LoginDto form, HttpSession session, RedirectAttributes ra) {
        throw new UnsupportedOperationException("TODO(이태윤): login 구현 필요");
    }

    /** 세션 invalidate 후 로그인 화면 이동. 반환 화면: redirect:/members/login. */
    @PostMapping("/members/logout")
    public String logout(HttpSession session) {
        throw new UnsupportedOperationException("TODO(이태윤): logout 구현 필요");
    }

    /** 본인 정보 조회. 비밀번호를 제외한 화면용 속성 Map 반환. 반환 화면: mypage. */
    @GetMapping("/members/profile")
    public String getMemberInfo(
            @RequestParam(name="edit", defaultValue="false") boolean edit,
            HttpSession session,
            Model model
    ) {
        throw new UnsupportedOperationException("TODO(이태윤): getMemberInfo 구현 필요");
    }

    /** 본인 정보 수정. 회원ID·비밀번호·가입일 변경 금지. 반환 화면: redirect:/members/profile. */
    @PostMapping("/members/update")
    public String updateMember(
            @RequestParam(name="name") String name,
            @RequestParam(name="birthDate", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate birthDate,
            @RequestParam(name="gender", required=false) String gender,
            @RequestParam(name="phone") String phone,
            @RequestParam(name="email", required=false) String email,
            @RequestParam(name="postalCode", required=false) String postalCode,
            @RequestParam(name="address", required=false) String address,
            @RequestParam(name="addressDetail", required=false) String addressDetail,
            @RequestParam(name="privacyRetentionYears", required=false) Integer privacyRetentionYears,
            HttpSession session,
            RedirectAttributes ra
    ) {
        throw new UnsupportedOperationException("TODO(이태윤): updateMember 구현 필요");
    }

    /** 초기 로그인 페이지로 이동. 반환 화면: redirect:/members/login. */
    @GetMapping("/")
    public String home() {
        throw new UnsupportedOperationException("TODO(이태윤): home 구현 필요");
    }

}
