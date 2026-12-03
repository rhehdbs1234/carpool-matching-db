// Rider.java — 담당: 여윤성
package carpool.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 탑승자 (회원ID PK/FK). */
public class Rider {
    private String memberId;

    public Rider() {}

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

}
