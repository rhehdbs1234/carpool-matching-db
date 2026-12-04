-- ==========================================================================
-- 카풀 매칭 관리 DB - 01. 스키마 / 트리거 / 프로시저 / 샘플 데이터
-- 담당 : 고도윤 (DB 구성, 저장 프로시저, 트리거)
-- 실행 : SQL Developer에서 파일 열고 F5(스크립트 실행)
-- → 다시 실행하면 기존 테이블을 지우고 처음 상태로 초기화됨
-- ==========================================================================

SET SERVEROUTPUT ON;

/* --------------------------------------------------------------------------
   0. 재실행용 초기화 (있으면 삭제, 없으면 넘어감)
   -------------------------------------------------------------------------- */
BEGIN
    FOR t IN (SELECT table_name FROM user_tables
               WHERE table_name IN ('신청상태이력', '카풀신청', '카풀게시글',
                                    '차량', '탑승자', '운전자', '개인회원')) LOOP
        EXECUTE IMMEDIATE 'DROP TABLE ' || t.table_name || ' CASCADE CONSTRAINTS PURGE';
    END LOOP;

    FOR s IN (SELECT sequence_name FROM user_sequences
               WHERE sequence_name IN ('게시글번호_SEQ', '신청번호_SEQ', '신청이력번호_SEQ')) LOOP
        EXECUTE IMMEDIATE 'DROP SEQUENCE ' || s.sequence_name;
    END LOOP;
END;
/

/* --------------------------------------------------------------------------
   1. 테이블 (요구사항 1~23)
   - 한글이 들어가는 컬럼은 VARCHAR2(n CHAR) : 바이트가 아니라 글자 수 기준
   -------------------------------------------------------------------------- */
CREATE TABLE 개인회원 (
    회원ID           VARCHAR2(20)       NOT NULL,
    비밀번호         VARCHAR2(60)       NOT NULL,
    이름             VARCHAR2(20 CHAR)  NOT NULL,
    생년월일         DATE,
    성별             VARCHAR2(1 CHAR),
    휴대폰번호       VARCHAR2(13)       NOT NULL,
    이메일           VARCHAR2(50),
    우편번호         VARCHAR2(5),
    기본주소         VARCHAR2(100 CHAR),
    상세주소         VARCHAR2(100 CHAR),
    회원가입일자     DATE DEFAULT SYSDATE NOT NULL,
    개인정보유효기간 NUMBER(1) DEFAULT 1,           -- 보관 기간(년)
    CONSTRAINT PK_개인회원       PRIMARY KEY (회원ID),
    CONSTRAINT UQ_회원_휴대폰    UNIQUE (휴대폰번호),
    CONSTRAINT CK_회원_성별      CHECK (성별 IN ('남', '여')),
    CONSTRAINT CK_회원_유효기간  CHECK (개인정보유효기간 IN (1, 3, 5))
);

CREATE TABLE 운전자 (
    회원ID       VARCHAR2(20)      NOT NULL,
    운전면허번호 VARCHAR2(15)      NOT NULL,
    면허인증상태 VARCHAR2(4 CHAR)  DEFAULT '미인증' NOT NULL,
    운전경력     NUMBER(2)         DEFAULT 0,       -- 년
    CONSTRAINT PK_운전자       PRIMARY KEY (회원ID),
    CONSTRAINT FK_운전자_회원  FOREIGN KEY (회원ID) REFERENCES 개인회원(회원ID),
    CONSTRAINT UQ_운전자_면허  UNIQUE (운전면허번호),
    CONSTRAINT CK_운전자_인증  CHECK (면허인증상태 IN ('미인증', '인증완료')),
    CONSTRAINT CK_운전자_경력  CHECK (운전경력 >= 0)
);

CREATE TABLE 탑승자 (
    회원ID VARCHAR2(20) NOT NULL,
    CONSTRAINT PK_탑승자       PRIMARY KEY (회원ID),
    CONSTRAINT FK_탑승자_회원  FOREIGN KEY (회원ID) REFERENCES 개인회원(회원ID)
);

CREATE TABLE 차량 (
    차량번호 VARCHAR2(20 CHAR) NOT NULL,
    차종     VARCHAR2(30 CHAR) NOT NULL,
    좌석수   NUMBER(2)         NOT NULL,            -- 운전석 포함 (요구사항 4)
    색상     VARCHAR2(20 CHAR),
    등록일자 DATE DEFAULT SYSDATE NOT NULL,
    회원ID   VARCHAR2(20)      NOT NULL,            -- 소유 운전자
    CONSTRAINT PK_차량         PRIMARY KEY (차량번호),
    CONSTRAINT FK_차량_운전자  FOREIGN KEY (회원ID) REFERENCES 운전자(회원ID),
    CONSTRAINT CK_차량_좌석수  CHECK (좌석수 BETWEEN 2 AND 15)
);

CREATE TABLE 카풀게시글 (
    게시글번호   NUMBER             NOT NULL,
    출발지역명   VARCHAR2(30 CHAR)  NOT NULL,
    출발상세위치 VARCHAR2(100 CHAR),
    도착지역명   VARCHAR2(30 CHAR)  NOT NULL,
    도착상세위치 VARCHAR2(100 CHAR),
    출발일시     DATE               NOT NULL,
    모집인원     NUMBER(2)          NOT NULL,
    비용         NUMBER(7)          DEFAULT 0 NOT NULL,
    게시상태     VARCHAR2(3 CHAR)   DEFAULT '모집중' NOT NULL,
    작성일시     DATE DEFAULT SYSDATE NOT NULL,
    회원ID       VARCHAR2(20)       NOT NULL,       -- 작성 운전자
    차량번호     VARCHAR2(20 CHAR)  NOT NULL,
    CONSTRAINT PK_게시글         PRIMARY KEY (게시글번호),
    CONSTRAINT FK_게시글_운전자  FOREIGN KEY (회원ID)   REFERENCES 운전자(회원ID),
    CONSTRAINT FK_게시글_차량    FOREIGN KEY (차량번호) REFERENCES 차량(차량번호),
    CONSTRAINT CK_게시글_모집    CHECK (모집인원 >= 1),
    CONSTRAINT CK_게시글_비용    CHECK (비용 >= 0),
    CONSTRAINT CK_게시글_상태    CHECK (게시상태 IN ('모집중', '마감'))
);

CREATE TABLE 카풀신청 (
    신청번호   NUMBER             NOT NULL,
    신청일시   DATE DEFAULT SYSDATE NOT NULL,
    신청상태   VARCHAR2(2 CHAR)   DEFAULT '대기' NOT NULL,   -- 등록 시 '대기' (요구사항 21)
    탑승인원수 NUMBER(2)          NOT NULL,
    요청사항   VARCHAR2(200 CHAR),
    회원ID     VARCHAR2(20)       NOT NULL,       -- 신청 탑승자
    게시글번호 NUMBER             NOT NULL,
    CONSTRAINT PK_신청         PRIMARY KEY (신청번호),
    CONSTRAINT FK_신청_탑승자  FOREIGN KEY (회원ID)     REFERENCES 탑승자(회원ID),
    CONSTRAINT FK_신청_게시글  FOREIGN KEY (게시글번호) REFERENCES 카풀게시글(게시글번호),
    CONSTRAINT CK_신청_상태    CHECK (신청상태 IN ('대기', '승인', '거절')),
    CONSTRAINT CK_신청_인원    CHECK (탑승인원수 >= 1)
);

CREATE TABLE 신청상태이력 (
    신청이력번호 NUMBER            NOT NULL,
    신청번호     NUMBER            NOT NULL,
    변경전상태   VARCHAR2(2 CHAR)  NOT NULL,
    변경후상태   VARCHAR2(2 CHAR)  NOT NULL,
    변경일시     DATE DEFAULT SYSDATE NOT NULL,
    CONSTRAINT PK_신청이력       PRIMARY KEY (신청이력번호),
    CONSTRAINT FK_신청이력_신청  FOREIGN KEY (신청번호) REFERENCES 카풀신청(신청번호)
);

/* --------------------------------------------------------------------------
   2. 시퀀스
   - 샘플 데이터가 게시글 101~103, 신청 500~505를 직접 쓰므로
     웹에서 새로 등록할 때 번호가 겹치지 않게 그 다음 번호부터 시작
   -------------------------------------------------------------------------- */
CREATE SEQUENCE 게시글번호_SEQ   START WITH 200 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE 신청번호_SEQ     START WITH 600 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE 신청이력번호_SEQ START WITH 1   INCREMENT BY 1 NOCACHE;

/* --------------------------------------------------------------------------
   3. 연쇄 트리거 (요구사항 22, 25)
      SP_신청_승인 → 카풀게시글 '마감' → [TRG_마감_자동거절] 대기 신청 '거절'
                                        → [TRG_신청상태_이력] 신청마다 이력 1건
   -------------------------------------------------------------------------- */

-- 3-1. 게시글이 '모집중' → '마감'으로 바뀌면 남은 '대기' 신청을 자동 '거절'
CREATE OR REPLACE TRIGGER TRG_마감_자동거절
AFTER UPDATE OF 게시상태 ON 카풀게시글
FOR EACH ROW
WHEN (OLD.게시상태 = '모집중' AND NEW.게시상태 = '마감')
BEGIN
    UPDATE 카풀신청
       SET 신청상태 = '거절'
     WHERE 게시글번호 = :NEW.게시글번호
       AND 신청상태 = '대기';
END;
/

-- 3-2. 신청상태가 '대기' → '승인'/'거절'로 바뀌면 신청상태이력에 1건 기록
--      (승인 프로시저, 웹의 거절 처리, 3-1의 자동 거절 모두 여기로 들어옴)
CREATE OR REPLACE TRIGGER TRG_신청상태_이력
AFTER UPDATE OF 신청상태 ON 카풀신청
FOR EACH ROW
WHEN (OLD.신청상태 = '대기' AND NEW.신청상태 IN ('승인', '거절'))
BEGIN
    INSERT INTO 신청상태이력 (신청이력번호, 신청번호, 변경전상태, 변경후상태, 변경일시)
    VALUES (신청이력번호_SEQ.NEXTVAL, :NEW.신청번호, :OLD.신청상태, :NEW.신청상태, SYSDATE);
END;
/

/* --------------------------------------------------------------------------
   4. 보조 트리거 : DB 차원 최종 검증 (요구사항 16, 23, 26)
      - 웹/JDBC에서 먼저 검사하더라도, 잘못된 데이터가 DB에 들어오는 것을 마지막으로 막음
   -------------------------------------------------------------------------- */

-- 4-1. 게시글 등록·수정 시 : 본인 차량인지, 모집 인원 ≤ 좌석 수 - 1 인지
CREATE OR REPLACE TRIGGER TRG_게시글_검증
BEFORE INSERT OR UPDATE OF 모집인원, 차량번호, 회원ID ON 카풀게시글
FOR EACH ROW
DECLARE
    V_좌석수 차량.좌석수%TYPE;
    V_소유자 차량.회원ID%TYPE;
BEGIN
    SELECT 좌석수, 회원ID
      INTO V_좌석수, V_소유자
      FROM 차량
     WHERE 차량번호 = :NEW.차량번호;

    IF V_소유자 <> :NEW.회원ID THEN
        RAISE_APPLICATION_ERROR(-20011, '본인이 등록한 차량만 게시글에 사용할 수 있습니다.');
    END IF;

    IF :NEW.모집인원 > V_좌석수 - 1 THEN
        RAISE_APPLICATION_ERROR(-20012, '모집 인원은 운전석을 뺀 좌석 수('
                                        || (V_좌석수 - 1) || '명) 이하여야 합니다.');
    END IF;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20013, '등록되지 않은 차량번호입니다.');
END;
/

-- 4-2. 신청 등록 시 : 마감된 게시글이면 신청 불가
CREATE OR REPLACE TRIGGER TRG_신청_마감확인
BEFORE INSERT ON 카풀신청
FOR EACH ROW
DECLARE
    V_게시상태 카풀게시글.게시상태%TYPE;
BEGIN
    SELECT 게시상태
      INTO V_게시상태
      FROM 카풀게시글
     WHERE 게시글번호 = :NEW.게시글번호;

    IF V_게시상태 = '마감' THEN
        RAISE_APPLICATION_ERROR(-20021, '마감된 게시글에는 신청할 수 없습니다.');
    END IF;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        RAISE_APPLICATION_ERROR(-20022, '존재하지 않는 게시글입니다.');
END;
/

/* --------------------------------------------------------------------------
   5. 승인 프로시저 (요구사항 15, 21, 24)
      IN  : 신청번호, 로그인한 운전자 회원ID
      OUT : 결과코드, 결과메시지  → 웹 화면에 그대로 표시
        0  승인 성공 (모집 인원이 다 차면 게시글 마감까지)
        1  게시글 작성자가 아님
        2  이미 마감된 게시글
        3  대기 상태가 아닌 신청
        4  잔여 좌석 부족
        9  존재하지 않는 신청번호
       -1  기타 DB 오류
   -------------------------------------------------------------------------- */
CREATE OR REPLACE PROCEDURE SP_신청_승인 (
    P_신청번호   IN  카풀신청.신청번호%TYPE,
    P_운전자ID   IN  카풀게시글.회원ID%TYPE,
    P_결과코드   OUT NUMBER,
    P_결과메시지 OUT VARCHAR2
)
IS
    V_게시글번호 카풀신청.게시글번호%TYPE;
    V_신청상태   카풀신청.신청상태%TYPE;
    V_탑승인원   카풀신청.탑승인원수%TYPE;
    V_작성자ID   카풀게시글.회원ID%TYPE;
    V_게시상태   카풀게시글.게시상태%TYPE;
    V_모집인원   카풀게시글.모집인원%TYPE;
    V_승인합계   NUMBER;
    V_잔여좌석   NUMBER;
BEGIN
    -- (1) 신청 정보
    SELECT 게시글번호, 신청상태, 탑승인원수
      INTO V_게시글번호, V_신청상태, V_탑승인원
      FROM 카풀신청
     WHERE 신청번호 = P_신청번호;

    -- (2) 게시글 정보 + 행 잠금
    --     두 신청을 동시에 승인해도 좌석 계산이 꼬이지 않도록 FOR UPDATE로 순서대로 처리
    SELECT 회원ID, 게시상태, 모집인원
      INTO V_작성자ID, V_게시상태, V_모집인원
      FROM 카풀게시글
     WHERE 게시글번호 = V_게시글번호
       FOR UPDATE;

    -- (3) 조건 검사
    IF P_운전자ID IS NULL OR V_작성자ID <> P_운전자ID THEN
        P_결과코드   := 1;
        P_결과메시지 := '게시글을 작성한 운전자만 승인할 수 있습니다.';

    ELSIF V_게시상태 <> '모집중' THEN
        P_결과코드   := 2;
        P_결과메시지 := '이미 마감된 게시글입니다.';

    ELSIF V_신청상태 <> '대기' THEN
        P_결과코드   := 3;
        P_결과메시지 := '대기 상태인 신청만 승인할 수 있습니다. (현재: ' || V_신청상태 || ')';

    ELSE
        -- (4) 잔여 좌석 = 모집 인원 - 승인된 탑승 인원 합계 (승인 건이 없으면 0)
        SELECT NVL(SUM(탑승인원수), 0)
          INTO V_승인합계
          FROM 카풀신청
         WHERE 게시글번호 = V_게시글번호
           AND 신청상태 = '승인';

        V_잔여좌석 := V_모집인원 - V_승인합계;

        IF V_탑승인원 > V_잔여좌석 THEN
            P_결과코드   := 4;
            P_결과메시지 := '잔여 좌석이 부족합니다. (잔여 ' || V_잔여좌석
                            || '석, 신청 ' || V_탑승인원 || '명)';
        ELSE
            -- (5) 승인 → TRG_신청상태_이력 실행
            UPDATE 카풀신청
               SET 신청상태 = '승인'
             WHERE 신청번호 = P_신청번호;

            -- (6) 모집 인원이 다 차면 마감 → TRG_마감_자동거절 → TRG_신청상태_이력 연쇄 실행
            IF V_잔여좌석 - V_탑승인원 = 0 THEN
                UPDATE 카풀게시글
                   SET 게시상태 = '마감'
                 WHERE 게시글번호 = V_게시글번호;

                P_결과코드   := 0;
                P_결과메시지 := '승인되었습니다. 모집 인원이 모두 차서 게시글이 마감되었습니다.';
            ELSE
                P_결과코드   := 0;
                P_결과메시지 := '승인되었습니다. (잔여 ' || (V_잔여좌석 - V_탑승인원) || '석)';
            END IF;
        END IF;
    END IF;

    COMMIT;   -- 성공·실패 모두 여기서 끝내서 게시글 잠금 해제
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        ROLLBACK;
        P_결과코드   := 9;
        P_결과메시지 := '존재하지 않는 신청번호입니다.';
    WHEN OTHERS THEN
        ROLLBACK;
        P_결과코드   := -1;
        P_결과메시지 := SUBSTR('처리 중 오류가 발생했습니다: ' || SQLERRM, 1, 200);
END;
/

/* --------------------------------------------------------------------------
   6. 샘플 데이터 (통학 카풀)
      ★ 테스트용 핵심 : 게시글 101 = 모집 3명, 500번 2명 승인 → 잔여 1석
                         501번 1명 대기, 502번 2명 대기
   -------------------------------------------------------------------------- */

-- 6-1. 개인회원
--      비밀번호는 웹 로그인(BCryptPasswordEncoder)용 BCrypt 해시 : 모든 샘플 계정 평문 비밀번호 = 1234
INSERT INTO 개인회원 VALUES ('driver01', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '김민준', TO_DATE('1999-03-14','YYYY-MM-DD'), '남', '010-1111-0001', 'driver01@example.com', '47285', '부산광역시 부산진구 중앙대로 680', '101동 1203호', TO_DATE('2026-09-01','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('driver02', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '이서연', TO_DATE('2000-07-22','YYYY-MM-DD'), '여', '010-1111-0002', 'driver02@example.com', '47545', '부산광역시 연제구 중앙대로 1050', '302호',         TO_DATE('2026-09-03','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider01',  '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '박지훈', TO_DATE('2002-01-05','YYYY-MM-DD'), '남', '010-2222-0001', 'rider01@example.com',  '47286', '부산광역시 부산진구 서면로 30',   '5층',            TO_DATE('2026-09-10','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider02',  '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '최유나', TO_DATE('2003-05-17','YYYY-MM-DD'), '여', '010-2222-0002', 'rider02@example.com',  '47287', '부산광역시 부산진구 전포대로 210', '1201호',        TO_DATE('2026-09-12','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider03',  '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '정현우', TO_DATE('2002-11-30','YYYY-MM-DD'), '남', '010-2222-0003', 'rider03@example.com',  '47288', '부산광역시 부산진구 가야대로 760', '202호',         TO_DATE('2026-09-15','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider04',  '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '강수빈', TO_DATE('2004-02-09','YYYY-MM-DD'), '여', '010-2222-0004', 'rider04@example.com',  '47546', '부산광역시 연제구 과정로 120',    '3층',            TO_DATE('2026-09-20','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider05',  '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '윤태호', TO_DATE('2001-08-25','YYYY-MM-DD'), '남', '010-2222-0005', 'rider05@example.com',  '48094', '부산광역시 해운대구 해운대로 620', '808호',         TO_DATE('2026-10-01','YYYY-MM-DD'), 5);

-- 6-2. 운전자 / 탑승자
INSERT INTO 운전자 VALUES ('driver01', '12-21-123456-01', '인증완료', 3);
INSERT INTO 운전자 VALUES ('driver02', '12-22-654321-02', '인증완료', 1);

INSERT INTO 탑승자 VALUES ('rider01');
INSERT INTO 탑승자 VALUES ('rider02');
INSERT INTO 탑승자 VALUES ('rider03');
INSERT INTO 탑승자 VALUES ('rider04');
INSERT INTO 탑승자 VALUES ('rider05');

-- 6-3. 차량 (좌석수는 운전석 포함)
INSERT INTO 차량 VALUES ('12가3456', '아반떼', 5, '흰색', TO_DATE('2026-09-05','YYYY-MM-DD'), 'driver01');
INSERT INTO 차량 VALUES ('56다7890', '카니발', 7, '검정', TO_DATE('2026-10-02','YYYY-MM-DD'), 'driver01');
INSERT INTO 차량 VALUES ('34나5678', '모닝',   4, '회색', TO_DATE('2026-09-08','YYYY-MM-DD'), 'driver02');

-- 6-4. 카풀게시글
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (101, '서면', '서면역 7번 출구', '동의대', '정보공학관 앞', TO_DATE('2026-12-08 08:10','YYYY-MM-DD HH24:MI'), 3, 2000, '모집중', TO_DATE('2026-11-30 21:00','YYYY-MM-DD HH24:MI'), 'driver01', '12가3456');

INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (102, '연산', '연산역 3번 출구', '동의대', '본관 앞',       TO_DATE('2026-12-08 08:30','YYYY-MM-DD HH24:MI'), 3, 1500, '모집중', TO_DATE('2026-12-01 20:00','YYYY-MM-DD HH24:MI'), 'driver02', '34나5678');

INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (103, '동의대', '정문',          '해운대', '해운대역 5번 출구', TO_DATE('2026-12-09 18:00','YYYY-MM-DD HH24:MI'), 6, 3000, '모집중', TO_DATE('2026-12-02 10:00','YYYY-MM-DD HH24:MI'), 'driver01', '56다7890');

-- 6-5. 카풀신청 (모두 '대기'로 등록)
INSERT INTO 카풀신청 VALUES (500, TO_DATE('2026-12-01 10:00','YYYY-MM-DD HH24:MI'), '대기', 2, '두 명이 같이 탑니다',   'rider01', 101);
INSERT INTO 카풀신청 VALUES (501, TO_DATE('2026-12-02 11:00','YYYY-MM-DD HH24:MI'), '대기', 1, NULL,                    'rider02', 101);
INSERT INTO 카풀신청 VALUES (502, TO_DATE('2026-12-02 11:30','YYYY-MM-DD HH24:MI'), '대기', 2, '친구와 함께 신청합니다', 'rider03', 101);
INSERT INTO 카풀신청 VALUES (503, TO_DATE('2026-12-02 13:00','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요',       'rider04', 102);
INSERT INTO 카풀신청 VALUES (504, TO_DATE('2026-12-03 09:00','YYYY-MM-DD HH24:MI'), '대기', 2, NULL,                    'rider05', 102);
INSERT INTO 카풀신청 VALUES (505, TO_DATE('2026-12-03 09:30','YYYY-MM-DD HH24:MI'), '대기', 1, NULL,                    'rider02', 103);

-- 6-6. 초기 상태 만들기 (트리거가 이력을 자동 기록)
--      500번 승인 → 게시글 101 잔여 1석 / 504번 거절 → 이력 조회 화면용 예시
UPDATE 카풀신청 SET 신청상태 = '승인' WHERE 신청번호 = 500;
UPDATE 카풀신청 SET 신청상태 = '거절' WHERE 신청번호 = 504;

COMMIT;

/* --------------------------------------------------------------------------
   7. 확인
   -------------------------------------------------------------------------- */
SELECT object_name, object_type, status
  FROM user_objects
 WHERE object_name IN ('SP_신청_승인', 'TRG_마감_자동거절', 'TRG_신청상태_이력',
                       'TRG_게시글_검증', 'TRG_신청_마감확인')
 ORDER BY object_type, object_name;
