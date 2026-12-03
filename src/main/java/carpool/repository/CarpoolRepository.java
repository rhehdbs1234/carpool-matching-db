// CarpoolRepository.java — 담당: 여윤성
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
public class CarpoolRepository {
    private final DataSource dataSource;

    public CarpoolRepository(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /** 기존 검색 결과 record의 필드 및 순서 유지. */
    public record SearchResult(
            long postId,
            String departure,
            String destination,
            LocalDateTime departureTime,
            String vehicleModel,
            int fare,
            int remainingSeats,
            String status
    ) {}

    /** 기존 서명 유지. PreparedStatement 동적 SQL, 승인 인원 합계로 잔여석 계산. */
    public List<SearchResult> findCarpools(
            String departure,
            String destination,
            LocalDate departureDate,
            String status
    ) throws SQLException {
        throw new UnsupportedOperationException("TODO(여윤성): findCarpools 구현 필요");
    }

    /** 기존 서명 유지. PreparedStatement 동적 SQL, 신청 결과와 상태 변경 이력 분리. */
    public ApplicationHistoryResult findHistory(
            String memberId,
            ApplicationHistorySearchCondition condition
    ) throws SQLException {
        throw new UnsupportedOperationException("TODO(여윤성): findHistory 구현 필요");
    }

    /** 게시글번호_SEQ로 번호 생성, 모집중 상태로 INSERT (JdbcTemplate). */
    public long insertCarpool(
            String memberId,
            String vehiclePlate,
            String departure,
            String departureDetail,
            String destination,
            String destinationDetail,
            LocalDateTime departureTime,
            int capacity,
            int fare
    ) {
        throw new UnsupportedOperationException("TODO(여윤성): insertCarpool 구현 필요");
    }

    /** 게시글, 차량, 운전자, 승인 인원을 조합하여 상세 조회. */
    public Optional<CarpoolDetailDto> findCarpoolById(long postId) {
        throw new UnsupportedOperationException("TODO(여윤성): findCarpoolById 구현 필요");
    }

    /** 작성자 ID 조건으로 본인 게시글 조회. */
    public List<CarpoolDetailDto> findCarpoolsByDriverId(String memberId) {
        throw new UnsupportedOperationException("TODO(여윤성): findCarpoolsByDriverId 구현 필요");
    }

    /** 작성자와 모집중 상태 확인; 이미 승인된 인원보다 적게 모집할 수 없음. JdbcTemplate; 반환값은 변경 건수. */
    public int updateCarpool(
            String memberId,
            long postId,
            String vehiclePlate,
            String departure,
            String departureDetail,
            String destination,
            String destinationDetail,
            LocalDateTime departureTime,
            int capacity,
            int fare
    ) {
        throw new UnsupportedOperationException("TODO(여윤성): updateCarpool 구현 필요");
    }

    /** 작성자·모집중 조건 UPDATE; 마감 트리거 동작. */
    public int updateCarpoolStatus(String memberId, long postId, String status) {
        throw new UnsupportedOperationException("TODO(여윤성): updateCarpoolStatus 구현 필요");
    }

}
