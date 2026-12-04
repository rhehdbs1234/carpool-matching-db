// VehicleController.java — 담당: 이태윤
package carpool.controller;

import carpool.domain.*;
import carpool.dto.*;
import java.util.List;
import carpool.service.*;
import jakarta.servlet.http.HttpSession;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** 요청 매핑 및 Model/redirect 응답. 세션 currentUser에서 권한 확인; message/error 전달. */
@Controller
@Profile("db")
public class VehicleController {
    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    /** 본인 차량 목록 조회. 반환 화면: vehicle-manage. */
    @GetMapping("/vehicles")
    public String getVehicles(
            @RequestParam(name="editPlate", required=false) String editPlate,
            HttpSession session,
            Model model
    ) {
        CurrentUser user = WebSupport.user(session);
        WebSupport.page(session, model, user);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyGet(session, user);
        String memberId = user.memberId();
        model.addAttribute("vehicles", List.of());
        model.addAttribute("editVehicle", null);
        try {
            model.addAttribute("vehicles", vehicleService.getVehicles(memberId));
            if (editPlate != null && !editPlate.isBlank()) model.addAttribute("editVehicle", vehicleService.getVehicle(memberId, editPlate));
        } catch (RuntimeException e) {
            model.addAttribute("error", WebSupport.error(e));
        }
        return "vehicle-manage";
    }

    /** 본인 차량 등록. 좌석수 2~15 확인. 반환 화면: redirect:/vehicles. */
    @PostMapping("/vehicles/register")
    public String registerVehicle(
            @RequestParam(name="plate") String plate,
            @RequestParam(name="model") String model,
            @RequestParam(name="seats") int seats,
            @RequestParam(name="color", required=false) String color,
            HttpSession session,
            RedirectAttributes ra
    ) {
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyPost(ra, user);
        try {
            vehicleService.registerVehicle(user.memberId(), plate, model, seats, color);
            ra.addFlashAttribute("message", "차량을 등록했습니다.");
            return "redirect:/vehicles";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/vehicles");
        }
    }

    /** 차량 소유자와 좌석수 및 기존 게시글 모집인원 확인 후 수정. 반환 화면: redirect:/vehicles. */
    @PostMapping("/vehicles/{id}/update")
    public String updateVehicle(
            @PathVariable("id") String id,
            @RequestParam(name="model") String model,
            @RequestParam(name="seats") int seats,
            @RequestParam(name="color", required=false) String color,
            HttpSession session,
            RedirectAttributes ra
    ) {
        CurrentUser user = WebSupport.user(session);
        if (WebSupport.notAllowed(user, "driver")) return WebSupport.denyPost(ra, user);
        try {
            vehicleService.updateVehicle(user.memberId(), id, model, seats, color);
            ra.addFlashAttribute("message", "차량 정보를 수정했습니다.");
            return "redirect:/vehicles";
        } catch (RuntimeException e) {
            return WebSupport.fail(ra, e, "redirect:/vehicles");
        }
    }

}
