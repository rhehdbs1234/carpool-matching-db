# 보고서 기준 20개 Use Case

기존 20개 Use Case의 설계명 유지. 각 메서드의 매개변수와 반환형은 해당 Java 파일의 실제 메서드 선언과 주석에 정의했다. 화면 표시용 GET 매핑은 Controller 파일의 매핑 선언과 TEAM_CONTRACT.md 참고. 실제 구현은 개인 브랜치에서 진행한다.

| Use Case | Controller | Service | Repository |
|---|---|---|---|
| 회원가입 | `POST /members/signup` | `registerMember()` | `insertMember()` |
| 로그인 | `POST /members/login` | `login()` | `findMemberById()` |
| 로그아웃 | `POST /members/logout` | `logout()` | - |
| 회원 정보 조회 | `GET /members/profile` | `getMemberInfo()` | `findMemberById()` |
| 회원 정보 수정 | `POST /members/update` | `updateMember()` | `updateMember()` |
| 차량 등록 | `POST /vehicles/register` | `registerVehicle()` | `insertVehicle()` |
| 차량 정보 조회 | `GET /vehicles` | `getVehicles()` | `findVehicles()` |
| 차량 정보 수정 | `POST /vehicles/{id}/update` | `updateVehicle()` | `updateVehicle()` |
| 카풀 게시글 등록 | `POST /carpools/create` | `createCarpool()` | `insertCarpool()` |
| 카풀 게시글 수정 | `POST /carpools/{id}/update` | `updateCarpool()` | `updateCarpool()` |
| 카풀 게시글 검색 | `GET /carpools` | `searchCarpools()` | `CarpoolRepository.findCarpools()` (기존 브랜치 규격) |
| 카풀 게시글 상세 조회 | `GET /carpools/{id}` | `getCarpoolDetail()` | `findCarpoolById()` |
| 본인 작성 게시글 조회 | `GET /carpools/my` | `getMyCarpools()` | `findCarpoolsByDriverId()` |
| 카풀 게시글 마감 | `POST /carpools/{id}/close` | `closeCarpool()` | `updateCarpoolStatus()` |
| 카풀 신청 | `POST /carpools/{id}/apply` | `applyCarpool()` | `insertApplication()` |
| 접수된 신청 조회 | `GET /carpools/{id}/applications` | `getApplications()` | `findApplicationsByPostId()` |
| 신청 승인 | `POST /applications/{id}/approve` | `approveApplication()` | `callApproveProcedure()` |
| 신청 거절 | `POST /applications/{id}/reject` | `rejectApplication()` | `updateApplicationStatus()` |
| 신청 결과 조회 | `GET /applications/my` | `getMyApplications()` | `CarpoolRepository.findHistory()` 빈 조건 재사용 |
| 신청 상태 변경 이력 조회 | `GET /applications/history` | `getHistory()` | `CarpoolRepository.findHistory()` (기존 위치 유지) |
