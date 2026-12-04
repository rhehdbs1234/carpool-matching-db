// ApplicationController.java — 담당: 이태윤
package carpool.controller;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
import java.util.List;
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
public class ApplicationController {
    private final ApplicationService applicationService;
    private final CarpoolService carpoolService;

    public ApplicationController(ApplicationService applicationService, CarpoolService carpoolService) {
        this.applicationService = applicationService;
        this.carpoolService = carpoolService;
    }

    /** 탑승자·모집 상태·인원 확인 후 대기 신청 등록. 반환 화면: redirect:/applications/my. */
    @PostMapping("/carpools/{id}/apply")
    public String applyCarpool(
            @PathVariable("id") long id,
            @ModelAttribute ApplicationRequestDto form,
            HttpSession session,
            RedirectAttributes ra
    ) {
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyPost(ra, user);
        try {
            long applicationId =
                    applicationService.applyCarpool(user.memberId(), id, form);

            ra.addFlashAttribute("message",
                    "카풀 신청을 등록했습니다. (신청번호: " + applicationId + ")");
            return "redirect:/applications/my";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/carpools/" + id);
        }
    }

    /** 작성자의 게시글에 접수된 신청 목록 조회. 반환 화면: application-manage. */
    @GetMapping("/carpools/{id}/applications")
    public String getApplications(@PathVariable("id") long id, HttpSession session, Model model) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyGet(session, user);
        try {
            String memberId = user.memberId();
            CarpoolDetailDto post = carpoolService.getCarpoolDetail(id);
            if (!memberId.equals(post.memberId())) throw new IllegalArgumentException("본인의 게시글만 관리할 수 있습니다.");
            List<DriverApplicationRow> rows = applicationService.getApplications(memberId, id);
            long pending = rows.stream().filter(row -> "대기".equals(row.status())).count();
            model.addAttribute("post", post);
            model.addAttribute("applications", rows);
            model.addAttribute("pendingCount", pending);
            model.addAttribute("histories", applicationService.getPostHistories(memberId, id));
            return "application-manage";
        } catch (RuntimeException e) {
            return WebSupport.failGet(session, e, "redirect:/carpools/my");
        }
    }

    /** 승인 프로시저 호출; 결과코드와 메시지 반환. 중복 이력 기록 금지. 반환 화면: redirect:/carpools/{postId}/applications. */
    @PostMapping("/applications/{id}/approve")
    public String approveApplication(@PathVariable("id") long id, HttpSession session, RedirectAttributes ra) {
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyPost(ra, user);
        String target = "redirect:/carpools/my";
        try {
            String memberId = user.memberId();
            long postId = applicationService.getApplicationPostId(memberId, id);
            target = "redirect:/carpools/" + postId + "/applications";
            ApprovalResult result = applicationService.approveApplication(memberId, id);
            // DTO success() 미구현 상태에도 기존 resultCode 규격으로 판단한다.
            if (result.resultCode() == 0) {
                ra.addFlashAttribute("message", result.resultMessage() == null ? "승인되었습니다." : result.resultMessage());
            } else {
                String message = result.resultCode() == -1 || result.resultMessage() == null
                        ? "신청 승인에 실패했습니다." : result.resultMessage();
                ra.addFlashAttribute("error", message);
            }
            return target;
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, target);
        }
    }

    /** 작성자와 대기 상태를 검사해 거절 처리. 반환 화면: redirect:/carpools/{postId}/applications. */
    @PostMapping("/applications/{id}/reject")
    public String rejectApplication(@PathVariable("id") long id, HttpSession session, RedirectAttributes ra) {
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyPost(ra, user);
        String target = "redirect:/carpools/my";
        try {
            String memberId = user.memberId();
            long postId = applicationService.getApplicationPostId(memberId, id);
            target = "redirect:/carpools/" + postId + "/applications";
            applicationService.rejectApplication(memberId, id);
            ra.addFlashAttribute("message", "신청을 거절했습니다.");
            return target;
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, target);
        }
    }

    /** 빈 검색 조건으로 본인 신청 결과와 이력을 조회. 반환 화면: application-result. */
    @GetMapping("/applications/my")
    public String getMyApplications(HttpSession session, Model model) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyGet(session, user);
        ApplicationHistorySearchCondition condition = new ApplicationHistorySearchCondition(null, null, null, null);
        prepareHistory(model, condition);
        try {
            addHistory(model, applicationService.getMyApplications(user.memberId()));
        } catch (RuntimeException e) {
            model.addAttribute("error", WebSupport.error(e));
        }
        return "application-result";
    }

    /** 기존 CarpoolRepository.findHistory 호출; 로그인 ID 기준. 반환 화면: application-result. */
    @GetMapping("/applications/history")
    public String getHistory(
            @RequestParam(name="departure", required=false) String departure,
            @RequestParam(name="destination", required=false) String destination,
            @RequestParam(name="applicationDate", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate applicationDate,
            @RequestParam(name="status", required=false) String status,
            HttpSession session,
            Model model
    ) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyGet(session, user);
        ApplicationHistorySearchCondition condition = new ApplicationHistorySearchCondition(departure, destination, applicationDate, status);
        prepareHistory(model, condition);
        try {
            addHistory(model, applicationService.getHistory(user.memberId(), condition));
        } catch (RuntimeException e) {
            model.addAttribute("error", WebSupport.error(e));
        }
        return "application-result";
    }


    private void prepareHistory(Model model, ApplicationHistorySearchCondition condition) {
        model.addAttribute("historySearch", condition);
        model.addAttribute("applications", List.of());
        model.addAttribute("statusHistories", List.of());
    }

    private void addHistory(Model model, ApplicationHistoryResult result) {
        model.addAttribute("applications", result.applications());
        model.addAttribute("statusHistories", result.statusHistories());
    }

}
