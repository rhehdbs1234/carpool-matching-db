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
        return new MemberRepository(jdbcTemplate);
    }

    /** 차량 Repository 등록. */
    @Bean
    public VehicleRepository vehicleRepository(JdbcTemplate jdbcTemplate) {
        return new VehicleRepository(jdbcTemplate);
    }

    /** 기존 DataSource 생성자 유지. */
    @Bean
    public CarpoolRepository carpoolRepository(DataSource dataSource) {
        return new CarpoolRepository(dataSource);
    }

    /** 신청 Repository 등록. */
    @Bean
    public ApplicationRepository applicationRepository(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        return new ApplicationRepository(dataSource, jdbcTemplate);
    }

    /** BCryptPasswordEncoder 사용. */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder();
    }

    /** 회원 Service 등록. */
    @Bean
    public MemberService memberService(MemberRepository memberRepository, PasswordEncoder passwordEncoder) {
        return new MemberService(memberRepository, passwordEncoder);
    }

    /** 차량 Service 등록. */
    @Bean
    public VehicleService vehicleService(VehicleRepository vehicleRepository) {
        return new VehicleService(vehicleRepository);
    }

    /** 카풀 Service 등록. */
    @Bean
    public CarpoolService carpoolService(CarpoolRepository carpoolRepository, VehicleRepository vehicleRepository) {
        return new CarpoolService(carpoolRepository, vehicleRepository);
    }

    /** 신청 Service 등록. */
    @Bean
    public ApplicationService applicationService(
            ApplicationRepository applicationRepository,
            CarpoolRepository carpoolRepository
    ) {
        return new ApplicationService(applicationRepository, carpoolRepository);
    }

}
