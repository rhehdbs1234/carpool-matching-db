// VehicleController.java — 담당: 이태윤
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
        throw new UnsupportedOperationException("TODO(이태윤): getVehicles 구현 필요");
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
        throw new UnsupportedOperationException("TODO(이태윤): registerVehicle 구현 필요");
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
        throw new UnsupportedOperationException("TODO(이태윤): updateVehicle 구현 필요");
    }

}
