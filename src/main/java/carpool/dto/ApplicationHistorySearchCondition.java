package carpool.dto;

import java.time.LocalDate;

/**
 * 화면 10(탑승자 신청 결과 및 이력) 검색 조건 DTO.
 * 로그인한 회원 ID는 클라이언트 입력에 포함하지 않고 서버에서 별도로 전달한다.
 */
public record ApplicationHistorySearchCondition(
        String departure,
        String destination,
        LocalDate applicationDate,
        String status
) {
    public ApplicationHistorySearchCondition {
        departure = normalize(departure);
        destination = normalize(destination);
        status = normalize(status);
    }

    public static ApplicationHistorySearchCondition empty() {
        return new ApplicationHistorySearchCondition(null, null, null, null);
    }

    public boolean hasDeparture() {
        return departure != null;
    }

    public boolean hasDestination() {
        return destination != null;
    }

    public boolean hasApplicationDate() {
        return applicationDate != null;
    }

    public boolean hasStatus() {
        return status != null;
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }
}
