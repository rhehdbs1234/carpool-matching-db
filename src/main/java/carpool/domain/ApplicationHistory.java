// ApplicationHistory.java — 담당: 여윤성
package carpool.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 신청상태이력 (DB 트리거가 기록). */
public class ApplicationHistory {
    private long historyId;
    private long applicationId;
    private String beforeStatus;
    private String afterStatus;
    private LocalDateTime changedAt;

    public ApplicationHistory() {}

    public long getHistoryId() { return historyId; }
    public void setHistoryId(long historyId) { this.historyId = historyId; }

    public long getApplicationId() { return applicationId; }
    public void setApplicationId(long applicationId) { this.applicationId = applicationId; }

    public String getBeforeStatus() { return beforeStatus; }
    public void setBeforeStatus(String beforeStatus) { this.beforeStatus = beforeStatus; }

    public String getAfterStatus() { return afterStatus; }
    public void setAfterStatus(String afterStatus) { this.afterStatus = afterStatus; }

    public LocalDateTime getChangedAt() { return changedAt; }
    public void setChangedAt(LocalDateTime changedAt) { this.changedAt = changedAt; }

}
