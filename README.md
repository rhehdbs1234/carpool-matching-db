# 카풀 매칭 관리 DB — 공용 프로젝트 뼈대

강의 예제 기반 Gradle / Java 17 / 패키지 carpool. 전체 파일 구조를 main에 공유하기 위한 개발 시작본이다. 기존 팀원 ZIP의 DB 스키마 및 Java 서명을 참고하되 업무 구현은 포함하지 않았다.

## 역할
| 담당 | 파일 |
|---|---|
| 이태윤 | controller, service, templates, static/css |
| 고도윤 | db |
| 여윤성 | repository, domain, dto |
| 공동 | SpringConfig, CarpoolApplication, 환경 설정, test |

DTO 11개, Domain 7개, Controller/Service/Repository 각 4개, HTML 10개, CSS 1개. HTML/CSS는 0바이트. Java 파일은 메서드 서명과 설명, 미구현 UnsupportedOperationException을 사용한다. 필드/getter/setter/record 및 생성자 주입은 데이터 구조 정의에 필요한 최소 코드다. SQL 2개는 주석만 포함한다. `docs/TEAM_CONTRACT.md`와 `docs/use-cases.md` 참고.

## GitHub 공유
기존 저장소에서 main을 가져와 작업 브랜치를 만든 후 새 파일을 추가하고 PR을 만든다. 이미 main에 있는 DB/Java 실제 코드를 이 주석/뼈대 파일로 덮어쓰지 않는다. 기존 팀원 브랜치와 동일 경로의 파일 충돌은 기존 구현을 선택하고 추가 시그니처만 반영한다. 기존 작성자 기록을 보존한다. HTML/CSS는 웹 담당 개인 브랜치에서 채운다.

## 빌드
기존 공용본의 build.gradle 유지(Java 17, Spring Boot 3.5.16). 강의 버전은 미확인. Gradle Wrapper 미포함: 설치된 Gradle에서 `gradle wrapper --gradle-version 8.14.3` 또는 강의 예제/Initializr의 호환 Wrapper를 복사한다. `gradlew.bat compileJava`로 확인한다. 현재 진입점 및 업무 메서드는 미구현 예외를 발생시키므로 실제 서비스 실행용이 아니며 테스트도 비활성화했다. DB 접속정보는 환경변수를 사용한다. 실제 Spring/Oracle 연동 검증은 구현 이후 진행한다.
