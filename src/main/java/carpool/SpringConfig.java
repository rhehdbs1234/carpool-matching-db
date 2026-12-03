// SpringConfig.java — 담당: 공동
package carpool;

import carpool.repository.*;
import carpool.service.*;
import javax.sql.DataSource;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** 강의 방식의 Bean 등록. db 프로필에서만 활성화. 중복 @Service/@Repository 등록 금지. */
@Configuration(proxyBeanMethods = false)
@Profile("db")
public class SpringConfig {
    /** 회원 Repository 등록. */
    @Bean
    public MemberRepository memberRepository(JdbcTemplate jdbcTemplate) {
        throw new UnsupportedOperationException("TODO(공동): memberRepository 구현 필요");
    }

    /** 차량 Repository 등록. */
    @Bean
    public VehicleRepository vehicleRepository(JdbcTemplate jdbcTemplate) {
        throw new UnsupportedOperationException("TODO(공동): vehicleRepository 구현 필요");
    }

    /** 기존 DataSource 생성자 유지. */
    @Bean
    public CarpoolRepository carpoolRepository(DataSource dataSource) {
        throw new UnsupportedOperationException("TODO(공동): carpoolRepository 구현 필요");
    }

    /** 신청 Repository 등록. */
    @Bean
    public ApplicationRepository applicationRepository(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        throw new UnsupportedOperationException("TODO(공동): applicationRepository 구현 필요");
    }

    /** BCryptPasswordEncoder 사용. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        throw new UnsupportedOperationException("TODO(공동): passwordEncoder 구현 필요");
    }

    /** 회원 Service 등록. */
    @Bean
    public MemberService memberService(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        throw new UnsupportedOperationException("TODO(공동): memberService 구현 필요");
    }

    /** 차량 Service 등록. */
    @Bean
    public VehicleService vehicleService(VehicleRepository vehicleRepository) {
        throw new UnsupportedOperationException("TODO(공동): vehicleService 구현 필요");
    }

    /** 카풀 Service 등록. */
    @Bean
    public CarpoolService carpoolService(CarpoolRepository carpoolRepository, VehicleRepository vehicleRepository) {
        throw new UnsupportedOperationException("TODO(공동): carpoolService 구현 필요");
    }

    /** 신청 Service 등록. */
    @Bean
    public ApplicationService applicationService(
            ApplicationRepository applicationRepository,
            CarpoolRepository carpoolRepository
    ) {
        throw new UnsupportedOperationException("TODO(공동): applicationService 구현 필요");
    }

}
