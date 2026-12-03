// MemberRepository.java — 담당: 여윤성
package carpool.repository;

import carpool.domain.*;
import carpool.dto.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.sql.DataSource;
import java.sql.SQLException;
import org.springframework.jdbc.core.JdbcTemplate;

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
        throw new UnsupportedOperationException("TODO(여윤성): findMemberById 구현 필요");
    }

    /** 회원 ID로 운전자 조회; 없으면 Optional.empty(). */
    public Optional<Driver> findDriverById(String memberId) {
        throw new UnsupportedOperationException("TODO(여윤성): findDriverById 구현 필요");
    }

    /** 탑승자 등록 여부 조회. */
    public boolean existsRider(String memberId) {
        throw new UnsupportedOperationException("TODO(여윤성): existsRider 구현 필요");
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
