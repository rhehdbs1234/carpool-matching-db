// MemberController.java — 담당: 이태윤
package carpool.controller;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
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
        return "login";
    }

    /** 회원가입 화면 표시. 반환 화면: signup. */
    @GetMapping("/members/signup")
    public String signupForm() {
        return "signup";
    }

    /** 입력 검증 및 회원·역할 등록. 비밀번호 BCrypt 해시 저장; 하나의 트랜잭션. 반환 화면: redirect:/members/login. */
    public String registerMember(SignupDto form, RedirectAttributes ra) {
        try {
            memberService.registerMember(form);
            ra.addFlashAttribute("message", "회원가입이 완료되었습니다. 로그인해 주세요.");
            return "redirect:/members/login";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/members/signup");
        }
    }

    /** 회원 ID/비밀번호 확인 및 역할 조회. 반환 화면: redirect:/carpools. */
    public String login(LoginDto form, HttpSession session, RedirectAttributes ra) {
        try {
            Optional<CurrentUser> result = memberService.login(form);
            if (result.isEmpty()) {
                ra.addFlashAttribute("error", "회원 ID 또는 비밀번호를 확인하세요.");
                return "redirect:/members/login";
            }
            // 기존 세션 ID를 교체해 세션 고정 공격을 방지한다.
            // 세션 ID 교체는 아래 HTTP 매핑 메서드에서 수행한다.
            session.setAttribute("currentUser", result.get());
            ra.addFlashAttribute("message", "로그인되었습니다.");
            return "redirect:/carpools";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/members/login");
        }
    }

    /** 세션 invalidate 후 로그인 화면 이동. 반환 화면: redirect:/members/login. */
    @PostMapping("/members/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/members/login";
    }

    /** 본인 정보 조회. 비밀번호를 제외한 화면용 속성 Map 반환. 반환 화면: mypage. */
    @GetMapping("/members/profile")
    public String getMemberInfo(
            @RequestParam(name="edit", defaultValue="false") boolean edit,
            HttpSession session,
            Model model
    ) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "member")) return WebSupport.denyGet(session, user);
        try {
            model.addAttribute("member", memberService.getMemberInfo(user.memberId()));
            model.addAttribute("driverInfo", memberService.getDriverInfo(user.memberId()).orElse(null));
            model.addAttribute("profileEditing", edit);
            return "mypage";
        } catch (RuntimeException e) {
            return WebSupport.failGet(session, e, "redirect:/carpools");
        }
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
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "member")) return WebSupport.denyPost(ra, user);
        try {
            memberService.updateMember(user.memberId(), name, birthDate, gender, phone, email, postalCode,
                    address, addressDetail, privacyRetentionYears);
            session.setAttribute("currentUser", new CurrentUser(user.memberId(), name.strip(), user.driver(), user.rider()));
            ra.addFlashAttribute("message", "회원 정보를 수정했습니다.");
            return "redirect:/members/profile";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/members/profile?edit=true");
        }
    }

    /** 초기 로그인 페이지로 이동. 반환 화면: redirect:/members/login. */
    @GetMapping("/")
    public String home() {
        return "redirect:/members/login";
    }


    /** 로그인/가입 화면에서도 세션 정보와 GET 오류 메시지를 전달한다. */
    @ModelAttribute
    public void addSessionModel(HttpSession session, Model model) {
        WebSupport.page(session, model);
    }

    /** 체크박스 미선택은 false, 날짜는 ISO로 명시적으로 바인딩한다. */
    @PostMapping("/members/signup")
    public String registerMember(
            @RequestParam(name="memberId") String memberId,
            @RequestParam(name="password") String password,
            @RequestParam(name="name") String name,
            @RequestParam(name="birthDate", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate birthDate,
            @RequestParam(name="gender", required=false) String gender,
            @RequestParam(name="phone") String phone,
            @RequestParam(name="email", required=false) String email,
            @RequestParam(name="postalCode", required=false) String postalCode,
            @RequestParam(name="address", required=false) String address,
            @RequestParam(name="addressDetail", required=false) String addressDetail,
            @RequestParam(name="privacyRetentionYears", required=false) Integer privacyRetentionYears,
            @RequestParam(name="driver", defaultValue="false") boolean driver,
            @RequestParam(name="rider", defaultValue="false") boolean rider,
            @RequestParam(name="licenseNumber", required=false) String licenseNumber,
            @RequestParam(name="drivingYears", required=false) Integer drivingYears,
            RedirectAttributes ra) {
        return registerMember(new SignupDto(memberId, password, name, birthDate, gender, phone, email,
                postalCode, address, addressDetail, privacyRetentionYears, driver, rider, licenseNumber, drivingYears), ra);
    }

    /** HTTP 로그인 경로에서 성공 시 기존 세션 ID를 갱신한다. */
    @PostMapping("/members/login")
    public String login(@RequestParam(name="memberId") String memberId,
                        @RequestParam(name="password") String password,
                        HttpSession session, RedirectAttributes ra,
                        jakarta.servlet.http.HttpServletRequest request) {
        String view = login(new LoginDto(memberId, password), session, ra);
        if ("redirect:/carpools".equals(view)) request.changeSessionId();
        return view;
    }

}

/** Controller 공통 세션·권한 확인과 안전한 오류 응답. */
final class WebSupport {
    private static final String GET_ERROR = "carpoolGetError";
    private WebSupport() {}
    static CurrentUser user(HttpSession session) {
        Object value = session.getAttribute("currentUser");
        return value instanceof CurrentUser u ? u : null;
    }
    static void page(HttpSession session, Model model) {
        page(session, model, user(session));
    }
    static void page(HttpSession session, Model model, CurrentUser user) {
        model.addAttribute("currentUser", user);
        Object error = session.getAttribute(GET_ERROR);
        if (error != null) {
            if (!model.containsAttribute("error")) model.addAttribute("error", error);
            session.removeAttribute(GET_ERROR);
        }
    }
    /** 로그인하지 않았거나 필요한 권한이 없는 경우 true 반환. */
    static boolean notAllowed(CurrentUser u, String role) {
        return u == null || !("member".equals(role)
                || ("driver".equals(role) && u.driver())
                || ("rider".equals(role) && u.rider()));
    }
    static String denyGet(HttpSession session, CurrentUser u) {
        session.setAttribute(GET_ERROR, u == null ? "로그인이 필요합니다." : "이 기능을 사용할 권한이 없습니다.");
        return u == null ? "redirect:/members/login" : "redirect:/carpools";
    }
    static String denyPost(RedirectAttributes ra, CurrentUser u) {
        ra.addFlashAttribute("error", u == null ? "로그인이 필요합니다." : "이 기능을 사용할 권한이 없습니다.");
        return u == null ? "redirect:/members/login" : "redirect:/carpools";
    }
    static String error(RuntimeException e) {
        if (e instanceof IllegalArgumentException && e.getMessage() != null) return e.getMessage();
        if (e instanceof org.springframework.dao.DuplicateKeyException) return "이미 등록된 정보입니다. 입력값을 확인하세요.";
        // SQL, 접속정보 등 내부 오류는 화면에 노출하지 않는다.
        System.getLogger("carpool.web").log(System.Logger.Level.WARNING, "요청 처리 실패: " + e.getClass().getSimpleName());
        return "처리 중 오류가 발생했습니다. 잠시 후 다시 시도하세요.";
    }
    static String fail(RedirectAttributes ra, RuntimeException e, String view) {
        ra.addFlashAttribute("error", error(e));
        return view;
    }
    static String failGet(HttpSession session, RuntimeException e, String view) {
        session.setAttribute(GET_ERROR, error(e));
        return view;
    }
}
