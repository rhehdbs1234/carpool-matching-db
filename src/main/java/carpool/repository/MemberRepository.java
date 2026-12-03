// MemberRepository.java — 담당: 여윤성
package carpool.repository;

import carpool.domain.*;
import carpool.dto.*;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

/** DB 접근. SpringConfig에서 Bean 등록. */
public class MemberRepository {
    private final JdbcTemplate jdbcTemplate;

    public MemberRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 개인회원 INSERT (JdbcTemplate). */
    public void insertMember(Member member) {
        throw new UnsupportedOperationException("TODO(여윤성): insertMember 구현 필요");
    }

    /** 운전자 INSERT (JdbcTemplate). */
    public void insertDriver(Driver driver) {
        throw new UnsupportedOperationException("TODO(여윤성): insertDriver 구현 필요");
    }

    /** 탑승자 INSERT (JdbcTemplate). */
    public void insertRider(Rider rider) {
        throw new UnsupportedOperationException("TODO(여윤성): insertRider 구현 필요");
    }

    /** 회원 ID로 단건 조회; 없으면 Optional.empty(). */
    public Optional<Member> findMemberById(String memberId) {
        validateMemberId(memberId);

        String sql = """
                SELECT 회원ID, 비밀번호, 이름, 생년월일, 성별, 휴대폰번호, 이메일,
                       우편번호, 기본주소, 상세주소, 회원가입일자, 개인정보유효기간
                  FROM 개인회원
                 WHERE 회원ID = ?
                """;
        try {
            List<Member> result = jdbcTemplate.query(sql, memberRowMapper(), memberId);
            return result.stream().findAny();
        } catch (DataAccessException e) {
            throw new IllegalStateException("회원 정보 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 회원 ID로 운전자 조회; 없으면 Optional.empty(). */
    public Optional<Driver> findDriverById(String memberId) {
        validateMemberId(memberId);

        String sql = """
                SELECT 회원ID, 운전면허번호, 면허인증상태, 운전경력
                  FROM 운전자
                 WHERE 회원ID = ?
                """;
        try {
            List<Driver> result = jdbcTemplate.query(sql, driverRowMapper(), memberId);
            return result.stream().findAny();
        } catch (DataAccessException e) {
            throw new IllegalStateException("운전자 정보 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 탑승자 등록 여부 조회. */
    public boolean existsRider(String memberId) {
        validateMemberId(memberId);

        String sql = """
                SELECT COUNT(*)
                  FROM 탑승자
                 WHERE 회원ID = ?
                """;
        try {
            Integer count = jdbcTemplate.queryForObject(sql, Integer.class, memberId);
            return count != null && count > 0;
        } catch (DataAccessException e) {
            throw new IllegalStateException("탑승자 등록 여부 조회 중 DB 오류가 발생했습니다.", e);
        }
    }

    private void validateMemberId(String memberId) {
        if (memberId == null || memberId.isBlank()) {
            throw new IllegalArgumentException("회원ID는 필수입니다.");
        }
    }

    private RowMapper<Member> memberRowMapper() {
        return (rs, rowNum) -> {
            Member member = new Member();
            member.setMemberId(rs.getString("회원ID"));
            member.setPasswordHash(rs.getString("비밀번호"));
            member.setName(rs.getString("이름"));
            Date birthDate = rs.getDate("생년월일");
            if (birthDate != null) {
                member.setBirthDate(birthDate.toLocalDate());
            }
            member.setGender(rs.getString("성별"));
            member.setPhone(rs.getString("휴대폰번호"));
            member.setEmail(rs.getString("이메일"));
            member.setPostalCode(rs.getString("우편번호"));
            member.setAddress(rs.getString("기본주소"));
            member.setAddressDetail(rs.getString("상세주소"));
            Timestamp joinedAt = rs.getTimestamp("회원가입일자");
            if (joinedAt != null) {
                member.setJoinedAt(joinedAt.toLocalDateTime());
            }
            int retentionYears = rs.getInt("개인정보유효기간");
            member.setPrivacyRetentionYears(rs.wasNull() ? null : retentionYears);
            return member;
        };
    }

    private RowMapper<Driver> driverRowMapper() {
        return (rs, rowNum) -> {
            Driver driver = new Driver();
            driver.setMemberId(rs.getString("회원ID"));
            driver.setLicenseNumber(rs.getString("운전면허번호"));
            driver.setLicenseStatus(rs.getString("면허인증상태"));
            int drivingYears = rs.getInt("운전경력");
            driver.setDrivingYears(rs.wasNull() ? null : drivingYears);
            return driver;
        };
    }

    /** 본인 정보 수정. 회원ID·비밀번호·가입일 변경 금지. JdbcTemplate; 반환값은 변경 건수. */
    public int updateMember(
            String memberId,
            String name,
            LocalDate birthDate,
            String gender,
            String phone,
            String email,
            String postalCode,
            String address,
            String addressDetail,
            Integer privacyRetentionYears
    ) {
        throw new UnsupportedOperationException("TODO(여윤성): updateMember 구현 필요");
    }

}
