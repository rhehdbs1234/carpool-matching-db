// ApplicationHistorySearchCondition.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 화면 10 검색 조건 (기존 브랜치 규격) */
public record ApplicationHistorySearchCondition(
        String departure,
        String destination,
        LocalDate applicationDate,
        String status
) {
    // TODO: compact constructor에서 빈 문자열/공백을 null로 정규화.
    /** 검색 조건이 없는 객체를 반환한다. */
    public static ApplicationHistorySearchCondition empty() {
        throw new UnsupportedOperationException("TODO(여윤성): empty 구현 필요");
    }

    /** 출발지 입력 여부. */
    public boolean hasDeparture() {
        throw new UnsupportedOperationException("TODO(여윤성): hasDeparture 구현 필요");
    }

    /** 도착지 입력 여부. */
    public boolean hasDestination() {
        throw new UnsupportedOperationException("TODO(여윤성): hasDestination 구현 필요");
    }

    /** 신청일자 입력 여부. */
    public boolean hasApplicationDate() {
        throw new UnsupportedOperationException("TODO(여윤성): hasApplicationDate 구현 필요");
    }

    /** 신청상태 입력 여부. */
    public boolean hasStatus() {
        throw new UnsupportedOperationException("TODO(여윤성): hasStatus 구현 필요");
    }
}
