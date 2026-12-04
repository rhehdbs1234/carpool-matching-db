// MemberRepository.java — 담당: 여윤성
package carpool.repository;

import carpool.domain.*;
import carpool.dto.*;
import java.sql.Date;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.SqlParameterValue;

/** DB 접근. SpringConfig에서 Bean 등록. */
public class MemberRepository {
    private final JdbcTemplate jdbcTemplate;

    public MemberRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 개인회원 INSERT (JdbcTemplate). */
    public void insertMember(Member member) {
        if (member == null) {
            throw new IllegalArgumentException("회원 정보는 필수입니다.");
        }
        validateMemberId(member.getMemberId());
        if (member.getPasswordHash() == null || member.getPasswordHash().isBlank()) {
            throw new IllegalArgumentException("비밀번호 해시는 필수입니다.");
        }
        if (member.getName() == null || member.getName().isBlank()) {
            throw new IllegalArgumentException("이름은 필수입니다.");
        }
        if (member.getPhone() == null || member.getPhone().isBlank()) {
            throw new IllegalArgumentException("휴대폰번호는 필수입니다.");
        }

        String sql = """
                INSERT INTO 개인회원 (
                    회원ID, 비밀번호, 이름, 생년월일, 성별, 휴대폰번호, 이메일,
                    우편번호, 기본주소, 상세주소, 회원가입일자, 개인정보유효기간
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NVL(?, SYSDATE), ?)
                """;
        LocalDate birthDate = member.getBirthDate();
        LocalDateTime joinedAt = member.getJoinedAt();
        try {
            int inserted = jdbcTemplate.update(
                    sql,
                    member.getMemberId(),
                    member.getPasswordHash(),
                    member.getName().strip(),
                    new SqlParameterValue(Types.DATE, birthDate == null ? null : Date.valueOf(birthDate)),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(member.getGender())),
                    member.getPhone().strip(),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(member.getEmail())),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(member.getPostalCode())),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(member.getAddress())),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(member.getAddressDetail())),
                    new SqlParameterValue(Types.TIMESTAMP, joinedAt == null ? null : Timestamp.valueOf(joinedAt)),
                    new SqlParameterValue(Types.INTEGER, member.getPrivacyRetentionYears())
            );
            if (inserted != 1) {
                throw new IllegalStateException("개인회원 등록에 실패했습니다.");
            }
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("이미 사용 중인 회원ID·휴대폰번호이거나 입력 형식이 올바르지 않습니다.", e);
        } catch (DataAccessException e) {
            throw new IllegalStateException("개인회원 등록 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 운전자 INSERT (JdbcTemplate). */
    public void insertDriver(Driver driver) {
        if (driver == null) {
            throw new IllegalArgumentException("운전자 정보는 필수입니다.");
        }
        validateMemberId(driver.getMemberId());
        if (driver.getLicenseNumber() == null || driver.getLicenseNumber().isBlank()) {
            throw new IllegalArgumentException("운전면허번호는 필수입니다.");
        }
        if (driver.getDrivingYears() != null && driver.getDrivingYears() < 0) {
            throw new IllegalArgumentException("운전경력은 0년 이상이어야 합니다.");
        }

        String licenseStatus = normalizeOptionalText(driver.getLicenseStatus());
        if (licenseStatus == null) {
            licenseStatus = "미인증";
        }

        String sql = """
                INSERT INTO 운전자 (회원ID, 운전면허번호, 면허인증상태, 운전경력)
                VALUES (?, ?, ?, ?)
                """;
        try {
            int inserted = jdbcTemplate.update(
                    sql,
                    driver.getMemberId(),
                    driver.getLicenseNumber(),
                    licenseStatus,
                    new SqlParameterValue(Types.INTEGER, driver.getDrivingYears())
            );
            if (inserted != 1) {
                throw new IllegalStateException("운전자 등록에 실패했습니다.");
            }
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("운전자 정보가 올바르지 않거나 이미 등록되어 있습니다.", e);
        } catch (DataAccessException e) {
            throw new IllegalStateException("운전자 등록 중 DB 오류가 발생했습니다.", e);
        }
    }

    /** 탑승자 INSERT (JdbcTemplate). */
    public void insertRider(Rider rider) {
        if (rider == null) {
            throw new IllegalArgumentException("탑승자 정보는 필수입니다.");
        }
        validateMemberId(rider.getMemberId());

        String sql = """
                INSERT INTO 탑승자 (회원ID)
                VALUES (?)
                """;
        try {
            int inserted = jdbcTemplate.update(sql, rider.getMemberId());
            if (inserted != 1) {
                throw new IllegalStateException("탑승자 등록에 실패했습니다.");
            }
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("탑승자 정보가 올바르지 않거나 이미 등록되어 있습니다.", e);
        } catch (DataAccessException e) {
            throw new IllegalStateException("탑승자 등록 중 DB 오류가 발생했습니다.", e);
        }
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
        validateMemberId(memberId);
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("이름은 필수입니다.");
        }
        if (phone == null || phone.isBlank()) {
            throw new IllegalArgumentException("휴대폰번호는 필수입니다.");
        }

        String sql = """
                UPDATE 개인회원
                   SET 이름 = ?,
                       생년월일 = ?,
                       성별 = ?,
                       휴대폰번호 = ?,
                       이메일 = ?,
                       우편번호 = ?,
                       기본주소 = ?,
                       상세주소 = ?,
                       개인정보유효기간 = ?
                 WHERE 회원ID = ?
                """;
        try {
            return jdbcTemplate.update(
                    sql,
                    name.strip(),
                    new SqlParameterValue(Types.DATE, birthDate == null ? null : Date.valueOf(birthDate)),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(gender)),
                    phone.strip(),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(email)),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(postalCode)),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(address)),
                    new SqlParameterValue(Types.VARCHAR, normalizeOptionalText(addressDetail)),
                    new SqlParameterValue(Types.INTEGER, privacyRetentionYears),
                    memberId
            );
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("회원 수정 정보가 올바르지 않거나 이미 사용 중인 휴대폰번호입니다.", e);
        } catch (DataAccessException e) {
            throw new IllegalStateException("회원 정보 수정 중 DB 오류가 발생했습니다.", e);
        }
    }

    private static String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.strip();
    }

}
