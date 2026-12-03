// Application.java — 담당: 여윤성
package carpool.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 카풀신청 (대기/승인/거절). */
public class Application {
    private long applicationId;
    private long postId;
    private String memberId;
    private String status;
    private String requestNote;
    private int passengerCount;
    private LocalDateTime appliedAt;

    public Application() {}

    public long getApplicationId() { return applicationId; }
    public void setApplicationId(long applicationId) { this.applicationId = applicationId; }

    public long getPostId() { return postId; }
    public void setPostId(long postId) { this.postId = postId; }

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getRequestNote() { return requestNote; }
    public void setRequestNote(String requestNote) { this.requestNote = requestNote; }

    public int getPassengerCount() { return passengerCount; }
    public void setPassengerCount(int passengerCount) { this.passengerCount = passengerCount; }

    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }

}
