// ApprovalResult.java — 담당: 여윤성
package carpool.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/** 승인 프로시저 결과 */
public record ApprovalResult(int resultCode, String resultMessage) {
    /** 결과코드가 0이면 성공이다. */
    public boolean success() {
        throw new UnsupportedOperationException("TODO(여윤성): success 구현 필요");
    }
}
