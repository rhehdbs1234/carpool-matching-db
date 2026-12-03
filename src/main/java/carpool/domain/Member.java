// Member.java — 담당: 여윤성
package carpool.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 개인회원 (비밀번호는 해시만 저장; Model에 passwordHash 전달 금지). */
public class Member {
    private String memberId;
    private String passwordHash;
    private String name;
    private String gender;
    private String phone;
    private String email;
    private String postalCode;
    private String address;
    private String addressDetail;
    private LocalDate birthDate;
    private LocalDateTime joinedAt;
    private Integer privacyRetentionYears;

    public Member() {}

    public String getMemberId() { return memberId; }
    public void setMemberId(String memberId) { this.memberId = memberId; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getAddressDetail() { return addressDetail; }
    public void setAddressDetail(String addressDetail) { this.addressDetail = addressDetail; }

    public LocalDate getBirthDate() { return birthDate; }
    public void setBirthDate(LocalDate birthDate) { this.birthDate = birthDate; }

    public LocalDateTime getJoinedAt() { return joinedAt; }
    public void setJoinedAt(LocalDateTime joinedAt) { this.joinedAt = joinedAt; }

    public Integer getPrivacyRetentionYears() { return privacyRetentionYears; }
    public void setPrivacyRetentionYears(Integer privacyRetentionYears) { this.privacyRetentionYears = privacyRetentionYears; }

}
