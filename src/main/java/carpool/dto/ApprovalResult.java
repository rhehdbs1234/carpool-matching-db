package carpool.dto;

/**
 * SP_신청_승인 저장 프로시저 호출 결과 DTO.
 * Oracle이 반환하는 결과 코드(0=승인 성공, 1/2/3/4/9/-1=실패/오류)와 메시지를 원형 그대로 보관한다.
 */
public record ApprovalResult(
        int resultCode,
        String resultMessage
) {
    /** 결과코드가 0이면 성공이다. */
    public boolean success() {
        return resultCode == 0;
    }
}
