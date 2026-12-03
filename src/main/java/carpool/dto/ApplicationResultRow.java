// ApplicationResultRow.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 화면 10 신청 결과 1행 (기존 브랜치 규격) */
public record ApplicationResultRow(
        long applicationId,
        String departure,
        String destination,
        int passengerCount,
        LocalDateTime appliedAt,
        String status
) {
    /** 출발지와 도착지를 연결해 반환한다. */
    public String route() {
        throw new UnsupportedOperationException("TODO(여윤성): route 구현 필요");
    }
}
