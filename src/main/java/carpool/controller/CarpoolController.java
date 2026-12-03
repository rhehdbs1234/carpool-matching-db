// CarpoolController.java — 담당: 이태윤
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
        throw new UnsupportedOperationException("TODO(이태윤): searchCarpools 구현 필요");
    }

    /** 게시글 상세 및 승인/잔여 인원 계산 결과 조회. 반환 화면: carpool-detail. */
    @GetMapping("/carpools/{id}")
    public String getCarpoolDetail(@PathVariable("id") long id, HttpSession session, Model model) {
        throw new UnsupportedOperationException("TODO(이태윤): getCarpoolDetail 구현 필요");
    }

    /** 작성자 본인 게시글 목록 조회. 반환 화면: carpool-manage. */
    @GetMapping("/carpools/my")
    public String getMyCarpools(HttpSession session, Model model) {
        throw new UnsupportedOperationException("TODO(이태윤): getMyCarpools 구현 필요");
    }

    /** 등록 양식과 본인 차량 목록 표시. 반환 화면: carpool-form. */
    @GetMapping("/carpools/create")
    public String createForm(HttpSession session, Model model) {
        throw new UnsupportedOperationException("TODO(이태윤): createForm 구현 필요");
    }

    /** 본인 게시글 수정 양식 표시. 반환 화면: carpool-form. */
    @GetMapping("/carpools/{id}/edit")
    public String editForm(@PathVariable("id") long id, HttpSession session, Model model) {
        throw new UnsupportedOperationException("TODO(이태윤): editForm 구현 필요");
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
        throw new UnsupportedOperationException("TODO(이태윤): createCarpool 구현 필요");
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
        throw new UnsupportedOperationException("TODO(이태윤): updateCarpool 구현 필요");
    }

    /** 작성자 확인 후 마감; DB 트리거가 자동 거절과 이력을 처리. 반환 화면: redirect:/carpools/my. */
    @PostMapping("/carpools/{id}/close")
    public String closeCarpool(@PathVariable("id") long id, HttpSession session, RedirectAttributes ra) {
        throw new UnsupportedOperationException("TODO(이태윤): closeCarpool 구현 필요");
    }

}
