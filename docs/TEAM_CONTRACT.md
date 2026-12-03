# 공용 구현 규격

- Java 17, Gradle 8.x, 이전 공용본 Spring Boot 3.5.16 설정 유지(강의 버전 미확인). package `carpool`. JPA/JavaScript 없음.
- 담당: 이태윤 Controller·Service·HTML·CSS, 여윤성 Repository·Domain·DTO, 고도윤 SQL, 공동 설정·테스트.
- Java 파일에 실제 시그니처 및 자료형을 선언했다. 생성자/접근자는 구조 정의이며 업무 메서드는 UnsupportedOperationException으로 미구현 표시한다. 기존 팀원의 구현은 포함하지 않는다.
- Domain은 private 필드, 기본 생성자, getter/setter. DTO는 record 11개. 화면 10의 기존 record 4개와 SearchResult/기존 검색 메서드 서명은 유지한다. record helper 및 정규화는 담당자가 구현한다.
- 회원ID/차량번호 String, 게시글/신청/이력번호 long, 인원·비용 int, nullable 숫자 Integer, 검색 날짜 LocalDate, 시간 LocalDateTime. 상태 모집중/마감, 대기/승인/거절, 미인증/인증완료, 남/여, 유효기간 1/3/5년, 좌석 2~15.
- 로그인 세션 currentUser(CurrentUser); 회원 ID는 세션에서 획득. 권한/소유권 검증 필수. message/error flash 속성. BCrypt 해시 사용; 샘플 계정 해시 변경 필요. 평문 비밀번호나 면허번호 원문은 Model/로그/세션에 전달하지 않는다.
- Service는 업무값/void, Repository 단건 Optional<T>, 목록 List<T>, 변경 int. 조회/검증 실패는 IllegalArgumentException, DB 오류는 IllegalStateException으로 변환. Controller는 일반 오류 메시지 전달.
- SpringConfig에서 Repository·Service Bean 등록, Controller는 @Controller와 db 프로필. DB_URL, DB_USERNAME, DB_PASSWORD 환경변수 사용. 회원가입 등 복합 등록 @Transactional. 기존 승인 프로시저 내부 COMMIT/ROLLBACK 유지, 승인 호출은 다른 트랜잭션과 분리. 게시글 잠금 후 상태 재검증.

## 화면 Model 계약
| 화면 | 입력 및 Model 속성 |
|---|---|
| 로그인 | memberId, password |
| 가입 | SignupDto 필드 |
| 회원정보 | member(Map<String,Object>: memberId,name,birthDate,gender,phone,email,postalCode,address,addressDetail,joinedAt,privacyRetentionYears), driverInfo(Map: maskedLicenseNumber,licenseStatus,drivingYears 또는 null), profileEditing; 수정은 개별 요청 매개변수 |
| 차량 | vehicles, editVehicle; plate,model,seats,color |
| 게시글 등록/수정 | carpoolForm(Carpool; 서버가 소유자·상태·ID 설정), vehicles, editing, approvedCount, postStatus; 등록/수정 요청은 메서드의 개별 필드 |
| 내 게시글 | posts(List<CarpoolDetailDto>) |
| 검색 | search(Map: departure,destination,departureDate,status; null 허용), posts(List<CarpoolRepository.SearchResult>) |
| 상세 | post(CarpoolDetailDto); passengerCount,requestNote |
| 신청 관리 | post,applications(List<DriverApplicationRow>),pendingCount,histories |
| 내 신청 이력 | historySearch(ApplicationHistorySearchCondition),applications(List<ApplicationResultRow>),statusHistories(List<ApplicationStatusHistoryRow>) |

- Controller에 로그인 필요 화면 currentUser 제공. 날짜 yyyy-MM-dd, 일시 yyyy-MM-dd'T'HH:mm. 화면 7은 vehicleModel 출력. 화면 10은 statusHistories. 기존 HTML의 변수명을 위 규격에 맞춰 개인 브랜치에서 수정한다.
- 삭제한 DTO 5개는 회원정보 Map, 개별 수정·등록 인자, 검색 Map/기존 검색 메서드로 대체한다. Map에 비밀번호 및 원본 면허번호를 담지 않는다.
- SQL은 원본 브랜치 기준의 설명 주석만 제공한다. 이미 존재하는 SQL/Java는 실제 코드를 유지하고 새 파일만 추가하거나 병합 충돌을 해결한다.
