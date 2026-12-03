// ApplicationController.java — 담당: 이태윤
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
        throw new UnsupportedOperationException("TODO(이태윤): applyCarpool 구현 필요");
    }

    /** 작성자의 게시글에 접수된 신청 목록 조회. 반환 화면: application-manage. */
    @GetMapping("/carpools/{id}/applications")
    public String getApplications(@PathVariable("id") long id, HttpSession session, Model model) {
        throw new UnsupportedOperationException("TODO(이태윤): getApplications 구현 필요");
    }

    /** 승인 프로시저 호출; 결과코드와 메시지 반환. 중복 이력 기록 금지. 반환 화면: redirect:/carpools/{postId}/applications. */
    @PostMapping("/applications/{id}/approve")
    public String approveApplication(@PathVariable("id") long id, HttpSession session, RedirectAttributes ra) {
        throw new UnsupportedOperationException("TODO(이태윤): approveApplication 구현 필요");
    }

    /** 작성자와 대기 상태를 검사해 거절 처리. 반환 화면: redirect:/carpools/{postId}/applications. */
    @PostMapping("/applications/{id}/reject")
    public String rejectApplication(@PathVariable("id") long id, HttpSession session, RedirectAttributes ra) {
        throw new UnsupportedOperationException("TODO(이태윤): rejectApplication 구현 필요");
    }

    /** 빈 검색 조건으로 본인 신청 결과와 이력을 조회. 반환 화면: application-result. */
    @GetMapping("/applications/my")
    public String getMyApplications(HttpSession session, Model model) {
        throw new UnsupportedOperationException("TODO(이태윤): getMyApplications 구현 필요");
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
        throw new UnsupportedOperationException("TODO(이태윤): getHistory 구현 필요");
    }

}
