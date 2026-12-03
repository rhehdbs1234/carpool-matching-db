// Driver.java — 담당: 여윤성
package carpool.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 운전자 (면허인증상태: 미인증/인증완료). */
public class Driver {
    private String memberId;
    private String licenseNumber;
    private String licenseStatus;
    private Integer drivingYears;

    public Driver() {}

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getLicenseNumber() { return licenseNumber; }
    public void setLicenseNumber(String licenseNumber) { this.licenseNumber = licenseNumber; }

    public String getLicenseStatus() { return licenseStatus; }
    public void setLicenseStatus(String licenseStatus) { this.licenseStatus = licenseStatus; }

    public Integer getDrivingYears() { return drivingYears; }
    public void setDrivingYears(Integer drivingYears) { this.drivingYears = drivingYears; }

}
