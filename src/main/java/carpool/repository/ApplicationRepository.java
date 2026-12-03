// ApplicationRepository.java — 담당: 여윤성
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
public class ApplicationRepository {
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;

    public ApplicationRepository(DataSource dataSource, JdbcTemplate jdbcTemplate) {
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
    }

    /** 신청번호_SEQ로 대기 신청 INSERT (JdbcTemplate). */
    public long insertApplication(String memberId, long postId, ApplicationRequestDto form) {
        throw new UnsupportedOperationException("TODO(여윤성): insertApplication 구현 필요");
    }

    /** 작성자의 접수 신청 목록 조회. */
    public List<DriverApplicationRow> findApplicationsByPostId(String driverId, long postId) {
        throw new UnsupportedOperationException("TODO(여윤성): findApplicationsByPostId 구현 필요");
    }

    /** 작성자의 접수 신청 이력 조회. */
    public List<ApplicationStatusHistoryRow> findHistoriesByPostId(String driverId, long postId) {
        throw new UnsupportedOperationException("TODO(여윤성): findHistoriesByPostId 구현 필요");
    }

    /** 신청이 본인 게시글 소속인지 확인하고 게시글번호 조회. */
    public Optional<Long> findPostIdByApplicationId(String driverId, long applicationId) {
        throw new UnsupportedOperationException("TODO(여윤성): findPostIdByApplicationId 구현 필요");
    }

    /** 작성자 및 대기 상태 조건 UPDATE (JdbcTemplate). */
    public int updateApplicationStatus(String driverId, long applicationId, String status) {
        throw new UnsupportedOperationException("TODO(여윤성): updateApplicationStatus 구현 필요");
    }

    /** CallableStatement: SP_신청_승인(신청번호 IN, 운전자ID IN, 코드 OUT, 메시지 OUT). 자체 COMMIT/ROLLBACK 유지. */
    public ApprovalResult callApproveProcedure(long applicationId, String driverId) throws SQLException {
        throw new UnsupportedOperationException("TODO(여윤성): callApproveProcedure 구현 필요");
    }

}
