// CarpoolController.java — 담당: 이태윤
package carpool.controller;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import carpool.service.*;
import jakarta.servlet.http.HttpSession;
import carpool.repository.CarpoolRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 요청 매핑 및 Model/redirect 응답. 세션 currentUser에서 권한 확인; message/error 전달. */
@Controller
@Profile("db")
public class CarpoolController {
    private final CarpoolService carpoolService;
    private final VehicleService vehicleService;

    public CarpoolController(CarpoolService carpoolService, VehicleService vehicleService) {
        this.carpoolService = carpoolService;
        this.vehicleService = vehicleService;
    }

    /** 기존 findCarpools 호출; 검색 조건이 없으면 해당 조건 생략. 반환 화면: carpool-search. */
    @GetMapping("/carpools")
    public String searchCarpools(
            @RequestParam(name="departure", required=false) String departure,
            @RequestParam(name="destination", required=false) String destination,
            @RequestParam(name="departureDate", required=false) @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) LocalDate departureDate,
            @RequestParam(name="status", required=false) String status,
            HttpSession session,
            Model model
    ) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "member")) return WebSupport.denyGet(session, user);
        Map<String, Object> search = new java.util.LinkedHashMap<>();
        search.put("departure", departure);
        search.put("destination", destination);
        search.put("departureDate", departureDate);
        search.put("status", status);
        model.addAttribute("search", search);
        List<CarpoolRepository.SearchResult> posts = List.of();

        try {
            posts = carpoolService.searchCarpools(
                    departure, destination, departureDate, status);
        } catch (RuntimeException e) {
            model.addAttribute("error", WebSupport.error(e));
        }

        model.addAttribute("posts", posts);
        return "carpool-search";
    }

    /** 게시글 상세 및 승인/잔여 인원 계산 결과 조회. 반환 화면: carpool-detail. */
    @GetMapping("/carpools/{id}")
    public String getCarpoolDetail(@PathVariable("id") long id, HttpSession session, Model model) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "member")) return WebSupport.denyGet(session, user);
        try {
            model.addAttribute("post", carpoolService.getCarpoolDetail(id));
            return "carpool-detail";
        } catch (RuntimeException e) {
            return WebSupport.failGet(session, e, "redirect:/carpools");
        }
    }

    /** 작성자 본인 게시글 목록 조회. 반환 화면: carpool-manage. */
    @GetMapping("/carpools/my")
    public String getMyCarpools(HttpSession session, Model model) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyGet(session, user);
        model.addAttribute("posts", List.of());
        try {
            model.addAttribute("posts", carpoolService.getMyCarpools(user.memberId()));
        } catch (RuntimeException e) {
            model.addAttribute("error", WebSupport.error(e));
        }
        return "carpool-manage";
    }

    /** 등록 양식과 본인 차량 목록 표시. 반환 화면: carpool-form. */
    @GetMapping("/carpools/create")
    public String createForm(HttpSession session, Model model) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyGet(session, user);
        try {
            String memberId = user.memberId();
            Carpool form = new Carpool();
            form.setMemberId(memberId);
            form.setCapacity(1);
            form.setStatus("모집중");
            model.addAttribute("carpoolForm", form);
            model.addAttribute("vehicles", vehicleService.getVehicles(memberId));
            model.addAttribute("editing", false);
            model.addAttribute("approvedCount", 0);
            model.addAttribute("postStatus", "모집중");
            return "carpool-form";
        } catch (RuntimeException e) {
            return WebSupport.failGet(session, e, "redirect:/carpools/my");
        }
    }

    /** 본인 게시글 수정 양식 표시. 반환 화면: carpool-form. */
    @GetMapping("/carpools/{id}/edit")
    public String editForm(@PathVariable("id") long id, HttpSession session, Model model) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyGet(session, user);
        try {
            String memberId = user.memberId();
            CarpoolDetailDto post = carpoolService.getCarpoolDetail(id);
            if (!memberId.equals(post.memberId()) || !"모집중".equals(post.status()))
                throw new IllegalArgumentException("본인의 모집중 게시글만 수정할 수 있습니다.");
            Carpool form = createEditForm(post, memberId);
            model.addAttribute("carpoolForm", form);
            model.addAttribute("vehicles", vehicleService.getVehicles(memberId));
            model.addAttribute("editing", true);
            model.addAttribute("approvedCount", post.approvedCount());
            model.addAttribute("postStatus", post.status());
            return "carpool-form";
        } catch (RuntimeException e) {
            return WebSupport.failGet(session, e, "redirect:/carpools/my");
        }
    }

    /** 본인 차량·모집인원·출발일시·비용 검사 후 게시글 등록. 반환 화면: redirect:/carpools/my. */
    @PostMapping("/carpools/create")
    public String createCarpool(
            @RequestParam(name="vehiclePlate") String vehiclePlate,
            @RequestParam(name="departure") String departure,
            @RequestParam(name="departureDetail", required=false) String departureDetail,
            @RequestParam(name="destination") String destination,
            @RequestParam(name="destinationDetail", required=false) String destinationDetail,
            @RequestParam(name="departureTime") @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime departureTime,
            @RequestParam(name="capacity") int capacity,
            @RequestParam(name="fare") int fare,
            HttpSession session,
            RedirectAttributes ra
    ) {
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyPost(ra, user);
        try {
            long postId = carpoolService.createCarpool(
                    user.memberId(), vehiclePlate,
                    departure, departureDetail, destination,
                    destinationDetail, departureTime, capacity, fare);

            ra.addFlashAttribute("message",
                    "카풀 게시글을 등록했습니다. (게시글번호: " + postId + ")");
            return "redirect:/carpools/my";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/carpools/create");
        }
    }

    /** 작성자와 모집중 상태 확인; 이미 승인된 인원보다 적게 모집할 수 없음. 반환 화면: redirect:/carpools/my. */
    @PostMapping("/carpools/{id}/update")
    public String updateCarpool(
            @PathVariable("id") long id,
            @RequestParam(name="vehiclePlate") String vehiclePlate,
            @RequestParam(name="departure") String departure,
            @RequestParam(name="departureDetail", required=false) String departureDetail,
            @RequestParam(name="destination") String destination,
            @RequestParam(name="destinationDetail", required=false) String destinationDetail,
            @RequestParam(name="departureTime") @DateTimeFormat(iso=DateTimeFormat.ISO.DATE_TIME) LocalDateTime departureTime,
            @RequestParam(name="capacity") int capacity,
            @RequestParam(name="fare") int fare,
            HttpSession session,
            RedirectAttributes ra
    ) {
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyPost(ra, user);
        try {
            carpoolService.updateCarpool(user.memberId(), id, vehiclePlate, departure, departureDetail,
                    destination, destinationDetail, departureTime, capacity, fare);
            ra.addFlashAttribute("message", "게시글을 수정했습니다.");
            return "redirect:/carpools/my";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/carpools/" + id + "/edit");
        }
    }

    /** 작성자 확인 후 마감; DB 트리거가 자동 거절과 이력을 처리. 반환 화면: redirect:/carpools/my. */
    @PostMapping("/carpools/{id}/close")
    public String closeCarpool(@PathVariable("id") long id, HttpSession session, RedirectAttributes ra) {
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyPost(ra, user);
        try {
            carpoolService.closeCarpool(user.memberId(), id);
            ra.addFlashAttribute("message", "게시글을 마감했습니다. 대기 신청은 DB에서 자동 거절됩니다.");
            return "redirect:/carpools/my";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/carpools/my");
        }
    }
    /** 게시글 수정에 사용할 양식 객체 생성. */
    private Carpool createEditForm(CarpoolDetailDto post, String memberId) {
        Carpool form = new Carpool();
        form.setPostId(post.postId());
        form.setMemberId(memberId);
        form.setVehiclePlate(post.vehiclePlate());
        form.setDeparture(post.departure());
        form.setDepartureDetail(post.departureDetail());
        form.setDestination(post.destination());
        form.setDestinationDetail(post.destinationDetail());
        form.setDepartureTime(post.departureTime());
        form.setCapacity(post.capacity());
        form.setFare(post.fare());
        form.setStatus(post.status());
        return form;
    }

}
