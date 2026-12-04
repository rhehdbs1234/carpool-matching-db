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
   - 샘플 데이터가 게시글 101~150, 신청 500~630을 직접 쓰므로
     웹에서 새로 등록할 때 번호가 겹치지 않게 그 다음 번호부터 시작
   -------------------------------------------------------------------------- */
CREATE SEQUENCE 게시글번호_SEQ   START WITH 200 INCREMENT BY 1 NOCACHE;
CREATE SEQUENCE 신청번호_SEQ     START WITH 1000 INCREMENT BY 1 NOCACHE;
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

/* --------------------------------------------------------------------------
   6-7. 검색·이력 조회용 추가 데이터 (101~103, 500~505는 위 그대로 유지)
   -------------------------------------------------------------------------- */
-- 6-7-1. 개인회원 추가 (운전자 driver03~15, 탑승자 rider06~40 / 비밀번호 동일 = 1234)
INSERT INTO 개인회원 VALUES ('driver03', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '연민준', TO_DATE('1991-04-25','YYYY-MM-DD'), '여', '010-1111-0003', 'driver03@example.com', '47545', '부산광역시 연제구 중앙대로 911', '461호', TO_DATE('2026-10-13','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('driver04', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '방영훈', TO_DATE('1999-06-06','YYYY-MM-DD'), '남', '010-1111-0004', 'driver04@example.com', '46987', '부산광역시 사상구 사상로 12', '9층', TO_DATE('2026-09-26','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('driver05', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '우채원', TO_DATE('1997-01-19','YYYY-MM-DD'), '남', '010-1111-0005', 'driver05@example.com', '47811', '부산광역시 동래구 충렬대로 217', '103동 103호', TO_DATE('2026-10-20','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('driver06', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '금소연', TO_DATE('1992-01-23','YYYY-MM-DD'), '남', '010-1111-0006', 'driver06@example.com', '47250', '부산광역시 부산진구 서면로 638', '1087호', TO_DATE('2026-10-06','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('driver07', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '홍소연', TO_DATE('2001-04-27','YYYY-MM-DD'), '남', '010-1111-0007', 'driver07@example.com', '48094', '부산광역시 해운대구 해운대로 46', '106동 1703호', TO_DATE('2026-09-16','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('driver08', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '서연우', TO_DATE('2000-01-16','YYYY-MM-DD'), '남', '010-1111-0008', 'driver08@example.com', '46241', '부산광역시 금정구 중앙대로 432', '119동 2102호', TO_DATE('2026-09-27','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('driver09', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '육성민', TO_DATE('1996-05-08','YYYY-MM-DD'), '남', '010-1111-0009', 'driver09@example.com', '47545', '부산광역시 연제구 중앙대로 328', '2층', TO_DATE('2026-10-14','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('driver10', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '선다인', TO_DATE('2000-11-04','YYYY-MM-DD'), '남', '010-1111-0010', 'driver10@example.com', '46524', '부산광역시 북구 만덕대로 713', '7층', TO_DATE('2026-10-27','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('driver11', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '채시우', TO_DATE('1999-06-27','YYYY-MM-DD'), '여', '010-1111-0011', 'driver11@example.com', '46987', '부산광역시 사상구 사상로 930', '120동 2101호', TO_DATE('2026-10-10','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('driver12', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '용수아', TO_DATE('2000-01-17','YYYY-MM-DD'), '여', '010-1111-0012', 'driver12@example.com', '47811', '부산광역시 동래구 충렬대로 903', '4층', TO_DATE('2026-10-14','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('driver13', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '현나연', TO_DATE('1999-03-18','YYYY-MM-DD'), '남', '010-1111-0013', 'driver13@example.com', '47250', '부산광역시 부산진구 서면로 718', '1116호', TO_DATE('2026-09-04','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('driver14', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '오지유', TO_DATE('2001-02-08','YYYY-MM-DD'), '남', '010-1111-0014', 'driver14@example.com', '46241', '부산광역시 금정구 중앙대로 749', '1021호', TO_DATE('2026-11-01','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('driver15', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '구유나', TO_DATE('1991-10-09','YYYY-MM-DD'), '남', '010-1111-0015', 'driver15@example.com', '47340', '부산광역시 부산진구 엄광로 827', '630호', TO_DATE('2026-09-29','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider06', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '원지호', TO_DATE('2003-10-19','YYYY-MM-DD'), '남', '010-2222-0006', 'rider06@example.com', '47340', '부산광역시 부산진구 엄광로 491', '880호', TO_DATE('2026-11-06','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider07', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '정재원', TO_DATE('2002-12-02','YYYY-MM-DD'), '여', '010-2222-0007', 'rider07@example.com', '48058', '부산광역시 해운대구 센텀중앙로 78', '271호', TO_DATE('2026-10-10','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider08', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '전연우', TO_DATE('2006-12-23','YYYY-MM-DD'), '여', '010-2222-0008', 'rider08@example.com', '49315', '부산광역시 사하구 낙동대로 694', '1447호', TO_DATE('2026-10-16','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider09', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '진시우', TO_DATE('2000-07-13','YYYY-MM-DD'), '여', '010-2222-0009', 'rider09@example.com', '47285', '부산광역시 부산진구 중앙대로 557', '1066호', TO_DATE('2026-11-15','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider10', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '방소율', TO_DATE('1999-04-08','YYYY-MM-DD'), '여', '010-2222-0010', 'rider10@example.com', '48058', '부산광역시 해운대구 센텀중앙로 655', '107동 1702호', TO_DATE('2026-10-14','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider11', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '한주원', TO_DATE('1999-05-12','YYYY-MM-DD'), '여', '010-2222-0011', 'rider11@example.com', '47285', '부산광역시 부산진구 중앙대로 268', '115동 2004호', TO_DATE('2026-09-10','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider12', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '천유진', TO_DATE('1999-12-26','YYYY-MM-DD'), '여', '010-2222-0012', 'rider12@example.com', '46241', '부산광역시 금정구 중앙대로 336', '12층', TO_DATE('2026-10-09','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('rider13', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '원서연', TO_DATE('1999-05-19','YYYY-MM-DD'), '남', '010-2222-0013', 'rider13@example.com', '47811', '부산광역시 동래구 충렬대로 698', '111동 1203호', TO_DATE('2026-11-18','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider14', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '한현우', TO_DATE('2006-03-09','YYYY-MM-DD'), '여', '010-2222-0014', 'rider14@example.com', '47545', '부산광역시 연제구 중앙대로 982', '1153호', TO_DATE('2026-09-25','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider15', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '오수아', TO_DATE('2000-10-16','YYYY-MM-DD'), '남', '010-2222-0015', 'rider15@example.com', '48058', '부산광역시 해운대구 센텀중앙로 311', '1411호', TO_DATE('2026-09-08','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider16', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '도재원', TO_DATE('2001-07-02','YYYY-MM-DD'), '여', '010-2222-0016', 'rider16@example.com', '46987', '부산광역시 사상구 사상로 413', '105동 2404호', TO_DATE('2026-10-11','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider17', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '오성민', TO_DATE('2004-04-18','YYYY-MM-DD'), '여', '010-2222-0017', 'rider17@example.com', '46524', '부산광역시 북구 만덕대로 463', '14층', TO_DATE('2026-10-07','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider18', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '한영훈', TO_DATE('2004-01-28','YYYY-MM-DD'), '남', '010-2222-0018', 'rider18@example.com', '48094', '부산광역시 해운대구 해운대로 929', '4층', TO_DATE('2026-11-01','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider19', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '소예준', TO_DATE('2003-11-25','YYYY-MM-DD'), '남', '010-2222-0019', 'rider19@example.com', '47545', '부산광역시 연제구 중앙대로 303', '5층', TO_DATE('2026-11-11','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider20', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '천영훈', TO_DATE('2006-02-04','YYYY-MM-DD'), '남', '010-2222-0020', 'rider20@example.com', '47340', '부산광역시 부산진구 엄광로 399', '11층', TO_DATE('2026-10-29','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('rider21', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '마소연', TO_DATE('2004-06-15','YYYY-MM-DD'), '남', '010-2222-0021', 'rider21@example.com', '47250', '부산광역시 부산진구 서면로 320', '309호', TO_DATE('2026-09-21','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider22', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '위아린', TO_DATE('2005-10-20','YYYY-MM-DD'), '여', '010-2222-0022', 'rider22@example.com', '47250', '부산광역시 부산진구 서면로 912', '113동 401호', TO_DATE('2026-09-05','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider23', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '문다은', TO_DATE('2001-07-18','YYYY-MM-DD'), '남', '010-2222-0023', 'rider23@example.com', '47811', '부산광역시 동래구 충렬대로 695', '109동 1604호', TO_DATE('2026-09-18','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider24', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '주재원', TO_DATE('2001-07-28','YYYY-MM-DD'), '남', '010-2222-0024', 'rider24@example.com', '47250', '부산광역시 부산진구 서면로 16', '604호', TO_DATE('2026-11-06','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('rider25', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '편태민', TO_DATE('1999-09-27','YYYY-MM-DD'), '여', '010-2222-0025', 'rider25@example.com', '49315', '부산광역시 사하구 낙동대로 612', '112동 2101호', TO_DATE('2026-10-16','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider26', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '여정우', TO_DATE('2000-03-10','YYYY-MM-DD'), '여', '010-2222-0026', 'rider26@example.com', '46987', '부산광역시 사상구 사상로 374', '110동 1902호', TO_DATE('2026-10-28','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider27', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '차서연', TO_DATE('1999-12-25','YYYY-MM-DD'), '남', '010-2222-0027', 'rider27@example.com', '49315', '부산광역시 사하구 낙동대로 896', '812호', TO_DATE('2026-10-25','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider28', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '석선우', TO_DATE('2003-10-05','YYYY-MM-DD'), '여', '010-2222-0028', 'rider28@example.com', '47545', '부산광역시 연제구 중앙대로 295', '1011호', TO_DATE('2026-09-29','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider29', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '채예준', TO_DATE('2003-09-23','YYYY-MM-DD'), '남', '010-2222-0029', 'rider29@example.com', '48058', '부산광역시 해운대구 센텀중앙로 149', '118동 2301호', TO_DATE('2026-10-16','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider30', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '허준혁', TO_DATE('2003-12-18','YYYY-MM-DD'), '남', '010-2222-0030', 'rider30@example.com', '48094', '부산광역시 해운대구 해운대로 729', '104호', TO_DATE('2026-10-15','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('rider31', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '하우진', TO_DATE('2003-05-24','YYYY-MM-DD'), '남', '010-2222-0031', 'rider31@example.com', '47285', '부산광역시 부산진구 중앙대로 355', '11층', TO_DATE('2026-09-16','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider32', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '엄은우', TO_DATE('2001-08-17','YYYY-MM-DD'), '여', '010-2222-0032', 'rider32@example.com', '47285', '부산광역시 부산진구 중앙대로 119', '119동 2403호', TO_DATE('2026-10-06','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('rider33', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '염나연', TO_DATE('2002-12-06','YYYY-MM-DD'), '여', '010-2222-0033', 'rider33@example.com', '48094', '부산광역시 해운대구 해운대로 22', '1481호', TO_DATE('2026-10-27','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider34', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '인수아', TO_DATE('2002-07-17','YYYY-MM-DD'), '여', '010-2222-0034', 'rider34@example.com', '49315', '부산광역시 사하구 낙동대로 183', '555호', TO_DATE('2026-10-11','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider35', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '이예나', TO_DATE('1999-03-09','YYYY-MM-DD'), '남', '010-2222-0035', 'rider35@example.com', '47811', '부산광역시 동래구 충렬대로 224', '1274호', TO_DATE('2026-09-14','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider36', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '천준혁', TO_DATE('2002-02-25','YYYY-MM-DD'), '남', '010-2222-0036', 'rider36@example.com', '46987', '부산광역시 사상구 사상로 52', '102동 1004호', TO_DATE('2026-11-01','YYYY-MM-DD'), 5);
INSERT INTO 개인회원 VALUES ('rider37', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '우정우', TO_DATE('2003-02-02','YYYY-MM-DD'), '여', '010-2222-0037', 'rider37@example.com', '49315', '부산광역시 사하구 낙동대로 350', '8층', TO_DATE('2026-09-24','YYYY-MM-DD'), 1);
INSERT INTO 개인회원 VALUES ('rider38', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '현아린', TO_DATE('1999-12-12','YYYY-MM-DD'), '여', '010-2222-0038', 'rider38@example.com', '46241', '부산광역시 금정구 중앙대로 348', '112동 1901호', TO_DATE('2026-10-28','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider39', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '소준혁', TO_DATE('2006-12-21','YYYY-MM-DD'), '남', '010-2222-0039', 'rider39@example.com', '47285', '부산광역시 부산진구 중앙대로 171', '108동 403호', TO_DATE('2026-09-03','YYYY-MM-DD'), 3);
INSERT INTO 개인회원 VALUES ('rider40', '$2a$10$8fbiU1x1ZuPOEBJihXCoaeqlZ0mHEZmoo/XTRE58kgp56if4IEQPi', '방연우', TO_DATE('1999-01-16','YYYY-MM-DD'), '여', '010-2222-0040', 'rider40@example.com', '47340', '부산광역시 부산진구 엄광로 281', '14층', TO_DATE('2026-10-14','YYYY-MM-DD'), 3);

-- 6-7-2. 운전자 / 탑승자 추가 (driver14, driver15 = 면허 미인증 → 게시글 없음)
INSERT INTO 운전자 VALUES ('driver03', '12-21-767335-03', '인증완료', 8);
INSERT INTO 운전자 VALUES ('driver04', '12-20-930255-04', '인증완료', 10);
INSERT INTO 운전자 VALUES ('driver05', '12-23-824898-05', '인증완료', 0);
INSERT INTO 운전자 VALUES ('driver06', '12-20-941963-06', '인증완료', 9);
INSERT INTO 운전자 VALUES ('driver07', '12-20-362990-07', '인증완료', 9);
INSERT INTO 운전자 VALUES ('driver08', '12-22-861665-08', '인증완료', 0);
INSERT INTO 운전자 VALUES ('driver09', '12-20-999420-09', '인증완료', 8);
INSERT INTO 운전자 VALUES ('driver10', '12-25-150752-10', '인증완료', 0);
INSERT INTO 운전자 VALUES ('driver11', '12-24-323985-11', '인증완료', 7);
INSERT INTO 운전자 VALUES ('driver12', '12-21-424892-12', '인증완료', 5);
INSERT INTO 운전자 VALUES ('driver13', '12-19-865861-13', '인증완료', 6);
INSERT INTO 운전자 VALUES ('driver14', '12-23-231967-14', '미인증', 10);
INSERT INTO 운전자 VALUES ('driver15', '12-22-471085-15', '미인증', 5);
INSERT INTO 탑승자 VALUES ('rider06');
INSERT INTO 탑승자 VALUES ('rider07');
INSERT INTO 탑승자 VALUES ('rider08');
INSERT INTO 탑승자 VALUES ('rider09');
INSERT INTO 탑승자 VALUES ('rider10');
INSERT INTO 탑승자 VALUES ('rider11');
INSERT INTO 탑승자 VALUES ('rider12');
INSERT INTO 탑승자 VALUES ('rider13');
INSERT INTO 탑승자 VALUES ('rider14');
INSERT INTO 탑승자 VALUES ('rider15');
INSERT INTO 탑승자 VALUES ('rider16');
INSERT INTO 탑승자 VALUES ('rider17');
INSERT INTO 탑승자 VALUES ('rider18');
INSERT INTO 탑승자 VALUES ('rider19');
INSERT INTO 탑승자 VALUES ('rider20');
INSERT INTO 탑승자 VALUES ('rider21');
INSERT INTO 탑승자 VALUES ('rider22');
INSERT INTO 탑승자 VALUES ('rider23');
INSERT INTO 탑승자 VALUES ('rider24');
INSERT INTO 탑승자 VALUES ('rider25');
INSERT INTO 탑승자 VALUES ('rider26');
INSERT INTO 탑승자 VALUES ('rider27');
INSERT INTO 탑승자 VALUES ('rider28');
INSERT INTO 탑승자 VALUES ('rider29');
INSERT INTO 탑승자 VALUES ('rider30');
INSERT INTO 탑승자 VALUES ('rider31');
INSERT INTO 탑승자 VALUES ('rider32');
INSERT INTO 탑승자 VALUES ('rider33');
INSERT INTO 탑승자 VALUES ('rider34');
INSERT INTO 탑승자 VALUES ('rider35');
INSERT INTO 탑승자 VALUES ('rider36');
INSERT INTO 탑승자 VALUES ('rider37');
INSERT INTO 탑승자 VALUES ('rider38');
INSERT INTO 탑승자 VALUES ('rider39');
INSERT INTO 탑승자 VALUES ('rider40');

-- 6-7-3. 차량 추가 (좌석수는 운전석 포함)
INSERT INTO 차량 VALUES ('69우6580', '셀토스', 5, '파랑', TO_DATE('2026-10-23','YYYY-MM-DD'), 'driver03');
INSERT INTO 차량 VALUES ('99로4564', '카니발', 7, '빨강', TO_DATE('2026-10-24','YYYY-MM-DD'), 'driver03');
INSERT INTO 차량 VALUES ('365저7081', '카니발', 7, '회색', TO_DATE('2026-10-24','YYYY-MM-DD'), 'driver04');
INSERT INTO 차량 VALUES ('149오7648', '그랜저', 5, '파랑', TO_DATE('2026-10-28','YYYY-MM-DD'), 'driver05');
INSERT INTO 차량 VALUES ('292무7333', 'K5', 5, '빨강', TO_DATE('2026-09-13','YYYY-MM-DD'), 'driver06');
INSERT INTO 차량 VALUES ('380너4320', '레이', 4, '남색', TO_DATE('2026-10-14','YYYY-MM-DD'), 'driver07');
INSERT INTO 차량 VALUES ('324나5054', '셀토스', 5, '은색', TO_DATE('2026-11-07','YYYY-MM-DD'), 'driver07');
INSERT INTO 차량 VALUES ('95서6544', '투싼', 5, '빨강', TO_DATE('2026-09-14','YYYY-MM-DD'), 'driver08');
INSERT INTO 차량 VALUES ('315무3575', '스포티지', 5, '회색', TO_DATE('2026-09-29','YYYY-MM-DD'), 'driver09');
INSERT INTO 차량 VALUES ('255러9200', '쏘렌토', 7, '검정', TO_DATE('2026-10-19','YYYY-MM-DD'), 'driver10');
INSERT INTO 차량 VALUES ('136소1956', '카니발', 7, '파랑', TO_DATE('2026-10-13','YYYY-MM-DD'), 'driver10');
INSERT INTO 차량 VALUES ('185다1021', '캐스퍼', 4, '은색', TO_DATE('2026-09-15','YYYY-MM-DD'), 'driver11');
INSERT INTO 차량 VALUES ('229오9776', '쏘렌토', 7, '회색', TO_DATE('2026-09-17','YYYY-MM-DD'), 'driver12');
INSERT INTO 차량 VALUES ('373서7630', '코나', 5, '회색', TO_DATE('2026-09-06','YYYY-MM-DD'), 'driver13');
INSERT INTO 차량 VALUES ('143서4921', '모닝', 4, '은색', TO_DATE('2026-09-29','YYYY-MM-DD'), 'driver14');
INSERT INTO 차량 VALUES ('43루8742', 'K5', 5, '빨강', TO_DATE('2026-10-28','YYYY-MM-DD'), 'driver15');

-- 6-7-4. 카풀게시글 추가
-- ★ 104 = 시연용 2 : 모집 4명, 506(2명)+507(1명) 승인 → 잔여 1석 / 대기 508(1명)·509(2명)·510(2명)·511(1명)
--         508 승인 → 마감 → 509·510·511 한꺼번에 자동 거절 (이력 여러 건 동시 생성)
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (104, '두실', '두실역 1번 출구', '동의대', '정보공학관 앞', TO_DATE('2026-12-09 08:00','YYYY-MM-DD HH24:MI'), 4, 2000, '모집중', TO_DATE('2026-12-02 22:00','YYYY-MM-DD HH24:MI'), 'driver03', '69우6580');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (105, '동의대', '중앙도서관 앞', '연산', '연산역 3번 출구', TO_DATE('2026-12-04 18:00','YYYY-MM-DD HH24:MI'), 3, 1500, '모집중', TO_DATE('2026-11-30 08:00','YYYY-MM-DD HH24:MI'), 'driver07', '324나5054');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (106, '동의대', '공학관 앞', '남포', '남포역 7번 출구', TO_DATE('2026-12-13 17:30','YYYY-MM-DD HH24:MI'), 2, 2500, '모집중', TO_DATE('2026-12-12 07:30','YYYY-MM-DD HH24:MI'), 'driver04', '365저7081');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (107, '사상', '사상역 3번 출구', '동의대', '정문', TO_DATE('2026-12-13 08:00','YYYY-MM-DD HH24:MI'), 4, 2000, '모집중', TO_DATE('2026-12-09 03:00','YYYY-MM-DD HH24:MI'), 'driver13', '373서7630');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (108, '연산', '연산역 3번 출구', '동의대', '정문', TO_DATE('2026-12-12 07:50','YYYY-MM-DD HH24:MI'), 3, 3500, '모집중', TO_DATE('2026-12-09 07:50','YYYY-MM-DD HH24:MI'), 'driver09', '315무3575');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (109, '연산', '연산역 3번 출구', '동의대', '정문', TO_DATE('2026-12-19 08:40','YYYY-MM-DD HH24:MI'), 1, 2000, '모집중', TO_DATE('2026-12-14 03:40','YYYY-MM-DD HH24:MI'), 'driver11', '185다1021');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (110, '부전', '부전역 1번 출구', '동의대', '정문', TO_DATE('2026-12-04 08:00','YYYY-MM-DD HH24:MI'), 2, 1500, '모집중', TO_DATE('2026-11-29 03:00','YYYY-MM-DD HH24:MI'), 'driver04', '365저7081');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (111, '동의대', '정보공학관 앞', '부전', '부전역 1번 출구', TO_DATE('2026-12-13 17:30','YYYY-MM-DD HH24:MI'), 4, 3000, '모집중', TO_DATE('2026-12-11 10:30','YYYY-MM-DD HH24:MI'), 'driver09', '315무3575');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (112, '센텀', '센텀시티역 6번 출구', '동의대', '정보공학관 앞', TO_DATE('2026-12-17 08:00','YYYY-MM-DD HH24:MI'), 4, 2500, '모집중', TO_DATE('2026-12-12 04:00','YYYY-MM-DD HH24:MI'), 'driver12', '229오9776');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (113, '사상', '사상역 3번 출구', '동의대', '본관 앞', TO_DATE('2026-12-01 07:30','YYYY-MM-DD HH24:MI'), 2, 2000, '모집중', TO_DATE('2026-11-29 00:30','YYYY-MM-DD HH24:MI'), 'driver10', '255러9200');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (114, '남포', '남포역 7번 출구', '동의대', '정문', TO_DATE('2026-12-11 07:30','YYYY-MM-DD HH24:MI'), 4, 2500, '모집중', TO_DATE('2026-12-07 04:30','YYYY-MM-DD HH24:MI'), 'driver13', '373서7630');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (115, '동의대', '중앙도서관 앞', '남포', '남포역 7번 출구', TO_DATE('2026-12-18 18:30','YYYY-MM-DD HH24:MI'), 2, 2000, '모집중', TO_DATE('2026-12-16 15:30','YYYY-MM-DD HH24:MI'), 'driver05', '149오7648');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (116, '양산', '양산역 1번 출구', '동의대', '중앙도서관 앞', TO_DATE('2026-12-19 08:40','YYYY-MM-DD HH24:MI'), 1, 2500, '모집중', TO_DATE('2026-12-17 05:40','YYYY-MM-DD HH24:MI'), 'driver13', '373서7630');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (117, '동래', '동래역 2번 출구', '동의대', '본관 앞', TO_DATE('2026-12-18 08:40','YYYY-MM-DD HH24:MI'), 3, 2000, '모집중', TO_DATE('2026-12-15 05:40','YYYY-MM-DD HH24:MI'), 'driver08', '95서6544');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (118, '두실', '두실역 1번 출구', '동의대', '공학관 앞', TO_DATE('2026-12-19 08:20','YYYY-MM-DD HH24:MI'), 4, 2500, '모집중', TO_DATE('2026-12-18 01:20','YYYY-MM-DD HH24:MI'), 'driver09', '315무3575');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (119, '동의대', '중앙도서관 앞', '하단', '하단역 5번 출구', TO_DATE('2026-12-17 17:00','YYYY-MM-DD HH24:MI'), 1, 2000, '모집중', TO_DATE('2026-12-16 12:00','YYYY-MM-DD HH24:MI'), 'driver12', '229오9776');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (120, '동의대', '정문', '남포', '남포역 7번 출구', TO_DATE('2026-12-06 18:00','YYYY-MM-DD HH24:MI'), 3, 2000, '모집중', TO_DATE('2026-12-02 09:00','YYYY-MM-DD HH24:MI'), 'driver11', '185다1021');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (121, '동래', '동래역 2번 출구', '동의대', '정문', TO_DATE('2026-12-05 07:30','YYYY-MM-DD HH24:MI'), 4, 1500, '모집중', TO_DATE('2026-11-30 03:30','YYYY-MM-DD HH24:MI'), 'driver13', '373서7630');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (122, '동의대', '공학관 앞', '두실', '두실역 1번 출구', TO_DATE('2026-12-13 18:30','YYYY-MM-DD HH24:MI'), 1, 2500, '모집중', TO_DATE('2026-12-10 12:30','YYYY-MM-DD HH24:MI'), 'driver03', '99로4564');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (123, '두실', '두실역 1번 출구', '동의대', '본관 앞', TO_DATE('2026-12-03 07:50','YYYY-MM-DD HH24:MI'), 4, 2000, '모집중', TO_DATE('2026-12-01 04:50','YYYY-MM-DD HH24:MI'), 'driver10', '136소1956');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (124, '연산', '연산역 3번 출구', '동의대', '본관 앞', TO_DATE('2026-12-15 08:40','YYYY-MM-DD HH24:MI'), 4, 1500, '모집중', TO_DATE('2026-12-11 05:40','YYYY-MM-DD HH24:MI'), 'driver10', '136소1956');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (125, '동의대', '본관 앞', '덕천', '덕천역 4번 출구', TO_DATE('2026-12-02 19:00','YYYY-MM-DD HH24:MI'), 2, 1500, '모집중', TO_DATE('2026-11-28 09:00','YYYY-MM-DD HH24:MI'), 'driver10', '136소1956');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (126, '동의대', '공학관 앞', '두실', '두실역 1번 출구', TO_DATE('2026-12-07 19:00','YYYY-MM-DD HH24:MI'), 3, 3000, '모집중', TO_DATE('2026-12-02 17:00','YYYY-MM-DD HH24:MI'), 'driver06', '292무7333');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (127, '동의대', '정보공학관 앞', '하단', '하단역 5번 출구', TO_DATE('2026-12-17 19:00','YYYY-MM-DD HH24:MI'), 3, 2000, '모집중', TO_DATE('2026-12-16 16:00','YYYY-MM-DD HH24:MI'), 'driver06', '292무7333');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (128, '서면', '서면역 7번 출구', '동의대', '공학관 앞', TO_DATE('2026-12-04 07:30','YYYY-MM-DD HH24:MI'), 2, 1500, '모집중', TO_DATE('2026-12-02 23:30','YYYY-MM-DD HH24:MI'), 'driver13', '373서7630');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (129, '동의대', '본관 앞', '양산', '양산역 1번 출구', TO_DATE('2026-12-05 17:00','YYYY-MM-DD HH24:MI'), 2, 1500, '모집중', TO_DATE('2026-12-04 17:00','YYYY-MM-DD HH24:MI'), 'driver03', '99로4564');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (130, '동래', '동래역 2번 출구', '동의대', '본관 앞', TO_DATE('2026-12-02 08:10','YYYY-MM-DD HH24:MI'), 3, 2000, '모집중', TO_DATE('2026-11-26 22:10','YYYY-MM-DD HH24:MI'), 'driver07', '380너4320');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (131, '두실', '두실역 1번 출구', '동의대', '본관 앞', TO_DATE('2026-12-12 08:10','YYYY-MM-DD HH24:MI'), 2, 2500, '모집중', TO_DATE('2026-12-09 01:10','YYYY-MM-DD HH24:MI'), 'driver11', '185다1021');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (132, '동의대', '본관 앞', '해운대', '해운대역 5번 출구', TO_DATE('2026-12-13 17:30','YYYY-MM-DD HH24:MI'), 2, 2000, '모집중', TO_DATE('2026-12-09 09:30','YYYY-MM-DD HH24:MI'), 'driver04', '365저7081');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (133, '동의대', '정문', '서면', '서면역 7번 출구', TO_DATE('2026-12-08 18:00','YYYY-MM-DD HH24:MI'), 3, 4000, '모집중', TO_DATE('2026-12-05 14:00','YYYY-MM-DD HH24:MI'), 'driver07', '380너4320');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (134, '덕천', '덕천역 4번 출구', '동의대', '정문', TO_DATE('2026-12-08 08:40','YYYY-MM-DD HH24:MI'), 3, 3000, '모집중', TO_DATE('2026-12-05 22:40','YYYY-MM-DD HH24:MI'), 'driver11', '185다1021');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (135, '동래', '동래역 2번 출구', '동의대', '중앙도서관 앞', TO_DATE('2026-12-01 07:50','YYYY-MM-DD HH24:MI'), 3, 2000, '모집중', TO_DATE('2026-11-27 21:50','YYYY-MM-DD HH24:MI'), 'driver08', '95서6544');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (136, '서면', '서면역 7번 출구', '동의대', '정보공학관 앞', TO_DATE('2026-12-18 08:20','YYYY-MM-DD HH24:MI'), 2, 3500, '모집중', TO_DATE('2026-12-16 00:20','YYYY-MM-DD HH24:MI'), 'driver09', '315무3575');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (137, '두실', '두실역 1번 출구', '동의대', '본관 앞', TO_DATE('2026-12-11 08:10','YYYY-MM-DD HH24:MI'), 4, 3500, '모집중', TO_DATE('2026-12-07 01:10','YYYY-MM-DD HH24:MI'), 'driver12', '229오9776');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (138, '동의대', '공학관 앞', '덕천', '덕천역 4번 출구', TO_DATE('2026-12-02 18:30','YYYY-MM-DD HH24:MI'), 2, 2500, '모집중', TO_DATE('2026-11-28 08:30','YYYY-MM-DD HH24:MI'), 'driver09', '315무3575');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (139, '동의대', '정문', '사상', '사상역 3번 출구', TO_DATE('2026-12-13 18:30','YYYY-MM-DD HH24:MI'), 1, 3000, '모집중', TO_DATE('2026-12-12 11:30','YYYY-MM-DD HH24:MI'), 'driver08', '95서6544');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (140, '동의대', '정보공학관 앞', '동래', '동래역 2번 출구', TO_DATE('2026-12-02 18:00','YYYY-MM-DD HH24:MI'), 4, 3000, '모집중', TO_DATE('2026-11-28 10:00','YYYY-MM-DD HH24:MI'), 'driver09', '315무3575');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (141, '하단', '하단역 5번 출구', '동의대', '정보공학관 앞', TO_DATE('2026-12-10 08:10','YYYY-MM-DD HH24:MI'), 4, 1000, '모집중', TO_DATE('2026-12-08 07:10','YYYY-MM-DD HH24:MI'), 'driver13', '373서7630');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (142, '두실', '두실역 1번 출구', '동의대', '정문', TO_DATE('2026-12-12 09:00','YYYY-MM-DD HH24:MI'), 1, 3500, '모집중', TO_DATE('2026-12-11 09:00','YYYY-MM-DD HH24:MI'), 'driver08', '95서6544');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (143, '남포', '남포역 7번 출구', '동의대', '공학관 앞', TO_DATE('2026-12-12 08:20','YYYY-MM-DD HH24:MI'), 1, 1000, '모집중', TO_DATE('2026-12-10 06:20','YYYY-MM-DD HH24:MI'), 'driver10', '255러9200');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (144, '사직', '사직역 2번 출구', '동의대', '공학관 앞', TO_DATE('2026-12-19 08:40','YYYY-MM-DD HH24:MI'), 3, 2000, '모집중', TO_DATE('2026-12-15 02:40','YYYY-MM-DD HH24:MI'), 'driver04', '365저7081');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (145, '부산대', '부산대역 1번 출구', '동의대', '본관 앞', TO_DATE('2026-12-16 07:30','YYYY-MM-DD HH24:MI'), 4, 1500, '모집중', TO_DATE('2026-12-14 02:30','YYYY-MM-DD HH24:MI'), 'driver04', '365저7081');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (146, '하단', '하단역 5번 출구', '동의대', '정보공학관 앞', TO_DATE('2026-12-07 09:00','YYYY-MM-DD HH24:MI'), 1, 2000, '모집중', TO_DATE('2026-12-06 02:00','YYYY-MM-DD HH24:MI'), 'driver06', '292무7333');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (147, '덕천', '덕천역 4번 출구', '동의대', '공학관 앞', TO_DATE('2026-12-04 08:40','YYYY-MM-DD HH24:MI'), 2, 3000, '모집중', TO_DATE('2026-12-03 05:40','YYYY-MM-DD HH24:MI'), 'driver05', '149오7648');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (148, '동의대', '정문', '센텀', '센텀시티역 6번 출구', TO_DATE('2026-12-01 18:30','YYYY-MM-DD HH24:MI'), 1, 2000, '모집중', TO_DATE('2026-11-28 08:30','YYYY-MM-DD HH24:MI'), 'driver13', '373서7630');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (149, '서면', '서면역 7번 출구', '동의대', '중앙도서관 앞', TO_DATE('2026-12-08 08:20','YYYY-MM-DD HH24:MI'), 2, 2500, '모집중', TO_DATE('2026-12-06 05:20','YYYY-MM-DD HH24:MI'), 'driver10', '255러9200');
INSERT INTO 카풀게시글 (게시글번호, 출발지역명, 출발상세위치, 도착지역명, 도착상세위치, 출발일시, 모집인원, 비용, 게시상태, 작성일시, 회원ID, 차량번호)
VALUES (150, '동래', '동래역 2번 출구', '동의대', '정문', TO_DATE('2026-12-09 08:00','YYYY-MM-DD HH24:MI'), 1, 2500, '모집중', TO_DATE('2026-12-05 08:00','YYYY-MM-DD HH24:MI'), 'driver03', '69우6580');

-- 6-7-5. 카풀신청 추가 (모두 '대기'로 등록 → 아래 6-8에서 승인·거절·마감 처리)
INSERT INTO 카풀신청 VALUES (506, TO_DATE('2026-12-03 09:00','YYYY-MM-DD HH24:MI'), '대기', 2, '두 명이 같이 탑니다', 'rider06', 104);
INSERT INTO 카풀신청 VALUES (507, TO_DATE('2026-12-03 09:40','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider07', 104);
INSERT INTO 카풀신청 VALUES (508, TO_DATE('2026-12-03 10:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider08', 104);
INSERT INTO 카풀신청 VALUES (509, TO_DATE('2026-12-03 11:00','YYYY-MM-DD HH24:MI'), '대기', 2, '친구와 함께 신청합니다', 'rider09', 104);
INSERT INTO 카풀신청 VALUES (510, TO_DATE('2026-12-03 11:40','YYYY-MM-DD HH24:MI'), '대기', 2, NULL, 'rider10', 104);
INSERT INTO 카풀신청 VALUES (511, TO_DATE('2026-12-03 12:20','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider11', 104);
INSERT INTO 카풀신청 VALUES (512, TO_DATE('2026-11-30 16:10','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider09', 105);
INSERT INTO 카풀신청 VALUES (513, TO_DATE('2026-11-30 17:50','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider31', 105);
INSERT INTO 카풀신청 VALUES (514, TO_DATE('2026-12-13 10:20','YYYY-MM-DD HH24:MI'), '대기', 1, '캐리어 하나 있습니다', 'rider27', 106);
INSERT INTO 카풀신청 VALUES (515, TO_DATE('2026-12-13 12:10','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider09', 106);
INSERT INTO 카풀신청 VALUES (516, TO_DATE('2026-12-10 00:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider36', 107);
INSERT INTO 카풀신청 VALUES (517, TO_DATE('2026-12-09 20:40','YYYY-MM-DD HH24:MI'), '대기', 1, '두 명이 같이 탑니다', 'rider29', 107);
INSERT INTO 카풀신청 VALUES (518, TO_DATE('2026-12-10 05:50','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider40', 107);
INSERT INTO 카풀신청 VALUES (519, TO_DATE('2026-12-10 02:50','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider12', 107);
INSERT INTO 카풀신청 VALUES (520, TO_DATE('2026-12-09 23:00','YYYY-MM-DD HH24:MI'), '대기', 2, '두 명이 같이 탑니다', 'rider06', 107);
INSERT INTO 카풀신청 VALUES (521, TO_DATE('2026-12-10 08:50','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider03', 108);
INSERT INTO 카풀신청 VALUES (522, TO_DATE('2026-12-09 15:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider30', 108);
INSERT INTO 카풀신청 VALUES (523, TO_DATE('2026-11-29 04:10','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider37', 110);
INSERT INTO 카풀신청 VALUES (524, TO_DATE('2026-12-11 22:30','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider23', 111);
INSERT INTO 카풀신청 VALUES (525, TO_DATE('2026-12-11 20:40','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider06', 111);
INSERT INTO 카풀신청 VALUES (526, TO_DATE('2026-12-12 11:00','YYYY-MM-DD HH24:MI'), '대기', 2, NULL, 'rider22', 111);
INSERT INTO 카풀신청 VALUES (527, TO_DATE('2026-12-12 01:00','YYYY-MM-DD HH24:MI'), '대기', 2, '캐리어 하나 있습니다', 'rider15', 111);
INSERT INTO 카풀신청 VALUES (528, TO_DATE('2026-12-11 16:10','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider25', 111);
INSERT INTO 카풀신청 VALUES (529, TO_DATE('2026-11-29 03:30','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider23', 113);
INSERT INTO 카풀신청 VALUES (530, TO_DATE('2026-12-08 01:30','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider38', 114);
INSERT INTO 카풀신청 VALUES (531, TO_DATE('2026-12-08 07:00','YYYY-MM-DD HH24:MI'), '대기', 1, '두 명이 같이 탑니다', 'rider22', 114);
INSERT INTO 카풀신청 VALUES (532, TO_DATE('2026-12-07 17:00','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider35', 114);
INSERT INTO 카풀신청 VALUES (533, TO_DATE('2026-12-17 14:10','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider10', 115);
INSERT INTO 카풀신청 VALUES (534, TO_DATE('2026-12-17 00:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider09', 115);
INSERT INTO 카풀신청 VALUES (535, TO_DATE('2026-12-17 12:00','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider24', 116);
INSERT INTO 카풀신청 VALUES (536, TO_DATE('2026-12-18 03:50','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider30', 116);
INSERT INTO 카풀신청 VALUES (537, TO_DATE('2026-12-18 08:10','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider29', 116);
INSERT INTO 카풀신청 VALUES (538, TO_DATE('2026-12-15 23:50','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider11', 117);
INSERT INTO 카풀신청 VALUES (539, TO_DATE('2026-12-16 01:00','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider34', 117);
INSERT INTO 카풀신청 VALUES (540, TO_DATE('2026-12-16 19:30','YYYY-MM-DD HH24:MI'), '대기', 2, '짐이 조금 있어요', 'rider11', 119);
INSERT INTO 카풀신청 VALUES (541, TO_DATE('2026-12-17 02:30','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider39', 119);
INSERT INTO 카풀신청 VALUES (542, TO_DATE('2026-12-17 02:40','YYYY-MM-DD HH24:MI'), '대기', 1, '두 명이 같이 탑니다', 'rider08', 119);
INSERT INTO 카풀신청 VALUES (543, TO_DATE('2026-12-17 06:10','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider07', 119);
INSERT INTO 카풀신청 VALUES (544, TO_DATE('2026-12-17 07:00','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider15', 119);
INSERT INTO 카풀신청 VALUES (545, TO_DATE('2026-12-03 08:30','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider33', 120);
INSERT INTO 카풀신청 VALUES (546, TO_DATE('2026-12-03 08:30','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider22', 120);
INSERT INTO 카풀신청 VALUES (547, TO_DATE('2026-12-03 10:20','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider40', 120);
INSERT INTO 카풀신청 VALUES (548, TO_DATE('2026-12-03 06:10','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider19', 120);
INSERT INTO 카풀신청 VALUES (549, TO_DATE('2026-12-02 14:30','YYYY-MM-DD HH24:MI'), '대기', 2, '조금 늦을 수도 있어요', 'rider05', 120);
INSERT INTO 카풀신청 VALUES (550, TO_DATE('2026-11-30 23:40','YYYY-MM-DD HH24:MI'), '대기', 2, '짐이 조금 있어요', 'rider06', 121);
INSERT INTO 카풀신청 VALUES (551, TO_DATE('2026-11-30 22:10','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider07', 121);
INSERT INTO 카풀신청 VALUES (552, TO_DATE('2026-12-01 08:10','YYYY-MM-DD HH24:MI'), '대기', 2, '친구와 함께 신청합니다', 'rider33', 121);
INSERT INTO 카풀신청 VALUES (553, TO_DATE('2026-11-30 21:40','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider38', 121);
INSERT INTO 카풀신청 VALUES (554, TO_DATE('2026-12-10 18:40','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider03', 122);
INSERT INTO 카풀신청 VALUES (555, TO_DATE('2026-12-11 16:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider19', 122);
INSERT INTO 카풀신청 VALUES (556, TO_DATE('2026-12-01 23:40','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider10', 123);
INSERT INTO 카풀신청 VALUES (557, TO_DATE('2026-12-01 16:10','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider33', 123);
INSERT INTO 카풀신청 VALUES (558, TO_DATE('2026-12-11 22:20','YYYY-MM-DD HH24:MI'), '대기', 2, '짐이 조금 있어요', 'rider33', 124);
INSERT INTO 카풀신청 VALUES (559, TO_DATE('2026-12-11 09:30','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider22', 124);
INSERT INTO 카풀신청 VALUES (560, TO_DATE('2026-12-03 12:30','YYYY-MM-DD HH24:MI'), '대기', 2, '짐이 조금 있어요', 'rider12', 126);
INSERT INTO 카풀신청 VALUES (561, TO_DATE('2026-12-03 17:30','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider13', 126);
INSERT INTO 카풀신청 VALUES (562, TO_DATE('2026-12-03 02:20','YYYY-MM-DD HH24:MI'), '대기', 2, NULL, 'rider19', 126);
INSERT INTO 카풀신청 VALUES (563, TO_DATE('2026-12-16 23:50','YYYY-MM-DD HH24:MI'), '대기', 1, '캐리어 하나 있습니다', 'rider17', 127);
INSERT INTO 카풀신청 VALUES (564, TO_DATE('2026-12-17 06:50','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider19', 127);
INSERT INTO 카풀신청 VALUES (565, TO_DATE('2026-12-17 11:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider30', 127);
INSERT INTO 카풀신청 VALUES (566, TO_DATE('2026-12-05 03:50','YYYY-MM-DD HH24:MI'), '대기', 2, '시간 맞춰 나가겠습니다', 'rider01', 129);
INSERT INTO 카풀신청 VALUES (567, TO_DATE('2026-12-04 23:00','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider30', 129);
INSERT INTO 카풀신청 VALUES (568, TO_DATE('2026-12-05 03:20','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider23', 129);
INSERT INTO 카풀신청 VALUES (569, TO_DATE('2026-11-28 00:20','YYYY-MM-DD HH24:MI'), '대기', 2, '두 명이 같이 탑니다', 'rider13', 130);
INSERT INTO 카풀신청 VALUES (570, TO_DATE('2026-12-09 14:10','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider13', 131);
INSERT INTO 카풀신청 VALUES (571, TO_DATE('2026-12-09 02:40','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider19', 131);
INSERT INTO 카풀신청 VALUES (572, TO_DATE('2026-12-10 06:50','YYYY-MM-DD HH24:MI'), '대기', 2, NULL, 'rider27', 131);
INSERT INTO 카풀신청 VALUES (573, TO_DATE('2026-12-09 21:10','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider15', 131);
INSERT INTO 카풀신청 VALUES (574, TO_DATE('2026-12-09 12:10','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider30', 132);
INSERT INTO 카풀신청 VALUES (575, TO_DATE('2026-12-09 18:40','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider23', 132);
INSERT INTO 카풀신청 VALUES (576, TO_DATE('2026-12-09 20:20','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider06', 132);
INSERT INTO 카풀신청 VALUES (577, TO_DATE('2026-12-09 14:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider14', 132);
INSERT INTO 카풀신청 VALUES (578, TO_DATE('2026-12-06 08:50','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider04', 133);
INSERT INTO 카풀신청 VALUES (579, TO_DATE('2026-12-06 18:10','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider02', 133);
INSERT INTO 카풀신청 VALUES (580, TO_DATE('2026-12-05 16:50','YYYY-MM-DD HH24:MI'), '대기', 2, '친구와 함께 신청합니다', 'rider08', 133);
INSERT INTO 카풀신청 VALUES (581, TO_DATE('2026-12-06 16:10','YYYY-MM-DD HH24:MI'), '대기', 1, '두 명이 같이 탑니다', 'rider14', 134);
INSERT INTO 카풀신청 VALUES (582, TO_DATE('2026-11-28 00:40','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider04', 135);
INSERT INTO 카풀신청 VALUES (583, TO_DATE('2026-11-28 04:50','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider13', 135);
INSERT INTO 카풀신청 VALUES (584, TO_DATE('2026-11-28 02:10','YYYY-MM-DD HH24:MI'), '대기', 1, '두 명이 같이 탑니다', 'rider19', 135);
INSERT INTO 카풀신청 VALUES (585, TO_DATE('2026-12-16 07:50','YYYY-MM-DD HH24:MI'), '대기', 2, NULL, 'rider31', 136);
INSERT INTO 카풀신청 VALUES (586, TO_DATE('2026-12-16 05:50','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider18', 136);
INSERT INTO 카풀신청 VALUES (587, TO_DATE('2026-12-16 10:50','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider26', 136);
INSERT INTO 카풀신청 VALUES (588, TO_DATE('2026-12-07 05:10','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider05', 137);
INSERT INTO 카풀신청 VALUES (589, TO_DATE('2026-12-07 21:50','YYYY-MM-DD HH24:MI'), '대기', 2, '짐이 조금 있어요', 'rider32', 137);
INSERT INTO 카풀신청 VALUES (590, TO_DATE('2026-12-07 15:30','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider37', 137);
INSERT INTO 카풀신청 VALUES (591, TO_DATE('2026-11-28 17:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider10', 138);
INSERT INTO 카풀신청 VALUES (592, TO_DATE('2026-11-28 23:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider17', 138);
INSERT INTO 카풀신청 VALUES (593, TO_DATE('2026-12-13 02:50','YYYY-MM-DD HH24:MI'), '대기', 2, '캐리어 하나 있습니다', 'rider12', 139);
INSERT INTO 카풀신청 VALUES (594, TO_DATE('2026-12-13 13:30','YYYY-MM-DD HH24:MI'), '대기', 2, NULL, 'rider35', 139);
INSERT INTO 카풀신청 VALUES (595, TO_DATE('2026-12-13 01:50','YYYY-MM-DD HH24:MI'), '대기', 1, '두 명이 같이 탑니다', 'rider10', 139);
INSERT INTO 카풀신청 VALUES (596, TO_DATE('2026-12-13 10:20','YYYY-MM-DD HH24:MI'), '대기', 2, NULL, 'rider31', 139);
INSERT INTO 카풀신청 VALUES (597, TO_DATE('2026-12-12 18:30','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider40', 139);
INSERT INTO 카풀신청 VALUES (598, TO_DATE('2026-11-29 08:20','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider18', 140);
INSERT INTO 카풀신청 VALUES (599, TO_DATE('2026-11-29 08:40','YYYY-MM-DD HH24:MI'), '대기', 2, '시간 맞춰 나가겠습니다', 'rider24', 140);
INSERT INTO 카풀신청 VALUES (600, TO_DATE('2026-11-29 02:10','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider21', 140);
INSERT INTO 카풀신청 VALUES (601, TO_DATE('2026-12-08 21:30','YYYY-MM-DD HH24:MI'), '대기', 2, '친구와 함께 신청합니다', 'rider19', 141);
INSERT INTO 카풀신청 VALUES (602, TO_DATE('2026-12-09 08:00','YYYY-MM-DD HH24:MI'), '대기', 1, '두 명이 같이 탑니다', 'rider13', 141);
INSERT INTO 카풀신청 VALUES (603, TO_DATE('2026-12-11 14:20','YYYY-MM-DD HH24:MI'), '대기', 2, '조금 늦을 수도 있어요', 'rider29', 142);
INSERT INTO 카풀신청 VALUES (604, TO_DATE('2026-12-11 19:00','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider07', 142);
INSERT INTO 카풀신청 VALUES (605, TO_DATE('2026-12-11 22:10','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider28', 142);
INSERT INTO 카풀신청 VALUES (606, TO_DATE('2026-12-11 23:30','YYYY-MM-DD HH24:MI'), '대기', 1, '캐리어 하나 있습니다', 'rider25', 142);
INSERT INTO 카풀신청 VALUES (607, TO_DATE('2026-12-12 05:20','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider17', 142);
INSERT INTO 카풀신청 VALUES (608, TO_DATE('2026-12-16 05:50','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider25', 144);
INSERT INTO 카풀신청 VALUES (609, TO_DATE('2026-12-15 20:30','YYYY-MM-DD HH24:MI'), '대기', 1, '캐리어 하나 있습니다', 'rider08', 144);
INSERT INTO 카풀신청 VALUES (610, TO_DATE('2026-12-16 02:00','YYYY-MM-DD HH24:MI'), '대기', 2, '캐리어 하나 있습니다', 'rider03', 144);
INSERT INTO 카풀신청 VALUES (611, TO_DATE('2026-12-14 19:00','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider09', 145);
INSERT INTO 카풀신청 VALUES (612, TO_DATE('2026-12-15 06:20','YYYY-MM-DD HH24:MI'), '대기', 1, '캐리어 하나 있습니다', 'rider03', 145);
INSERT INTO 카풀신청 VALUES (613, TO_DATE('2026-12-06 21:40','YYYY-MM-DD HH24:MI'), '대기', 2, NULL, 'rider28', 146);
INSERT INTO 카풀신청 VALUES (614, TO_DATE('2026-12-06 10:30','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider39', 146);
INSERT INTO 카풀신청 VALUES (615, TO_DATE('2026-12-06 14:50','YYYY-MM-DD HH24:MI'), '대기', 1, '캐리어 하나 있습니다', 'rider25', 146);
INSERT INTO 카풀신청 VALUES (616, TO_DATE('2026-12-06 20:40','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider15', 146);
INSERT INTO 카풀신청 VALUES (617, TO_DATE('2026-12-07 02:40','YYYY-MM-DD HH24:MI'), '대기', 2, '시간 맞춰 나가겠습니다', 'rider40', 146);
INSERT INTO 카풀신청 VALUES (618, TO_DATE('2026-12-03 11:30','YYYY-MM-DD HH24:MI'), '대기', 1, '시간 맞춰 나가겠습니다', 'rider36', 147);
INSERT INTO 카풀신청 VALUES (619, TO_DATE('2026-12-04 10:50','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider05', 147);
INSERT INTO 카풀신청 VALUES (620, TO_DATE('2026-12-03 17:40','YYYY-MM-DD HH24:MI'), '대기', 1, '캐리어 하나 있습니다', 'rider12', 147);
INSERT INTO 카풀신청 VALUES (621, TO_DATE('2026-12-03 22:40','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider21', 147);
INSERT INTO 카풀신청 VALUES (622, TO_DATE('2026-12-03 12:00','YYYY-MM-DD HH24:MI'), '대기', 1, NULL, 'rider24', 147);
INSERT INTO 카풀신청 VALUES (623, TO_DATE('2026-11-29 13:40','YYYY-MM-DD HH24:MI'), '대기', 1, '친구와 함께 신청합니다', 'rider10', 148);
INSERT INTO 카풀신청 VALUES (624, TO_DATE('2026-11-29 05:20','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider14', 148);
INSERT INTO 카풀신청 VALUES (625, TO_DATE('2026-11-28 21:10','YYYY-MM-DD HH24:MI'), '대기', 2, '조금 늦을 수도 있어요', 'rider34', 148);
INSERT INTO 카풀신청 VALUES (626, TO_DATE('2026-11-28 10:30','YYYY-MM-DD HH24:MI'), '대기', 1, '조금 늦을 수도 있어요', 'rider31', 148);
INSERT INTO 카풀신청 VALUES (627, TO_DATE('2026-12-06 23:20','YYYY-MM-DD HH24:MI'), '대기', 1, '캐리어 하나 있습니다', 'rider01', 149);
INSERT INTO 카풀신청 VALUES (628, TO_DATE('2026-12-06 15:50','YYYY-MM-DD HH24:MI'), '대기', 2, '조금 늦을 수도 있어요', 'rider17', 149);
INSERT INTO 카풀신청 VALUES (629, TO_DATE('2026-12-06 19:50','YYYY-MM-DD HH24:MI'), '대기', 2, '친구와 함께 신청합니다', 'rider07', 149);
INSERT INTO 카풀신청 VALUES (630, TO_DATE('2026-12-05 22:10','YYYY-MM-DD HH24:MI'), '대기', 1, '짐이 조금 있어요', 'rider15', 150);

-- 6-8. 추가 데이터 상태 처리 (트리거가 이력을 자동 기록)
--      승인/거절 → TRG_신청상태_이력 / 모집 인원이 다 찬 게시글 마감 → TRG_마감_자동거절 → 남은 대기 신청 자동 거절
UPDATE 카풀신청 SET 신청상태 = '승인' WHERE 신청번호 IN (506, 507, 513, 520, 523, 526, 530, 531, 533, 536, 541, 545, 546, 548, 550);
UPDATE 카풀신청 SET 신청상태 = '승인' WHERE 신청번호 IN (554, 556, 558, 559, 561, 562, 563, 565, 566, 570, 575, 576, 578, 579, 581);
UPDATE 카풀신청 SET 신청상태 = '승인' WHERE 신청번호 IN (582, 583, 584, 585, 591, 592, 595, 598, 599, 601, 605, 608, 609, 611, 618);
UPDATE 카풀신청 SET 신청상태 = '승인' WHERE 신청번호 IN (619, 624, 627);
UPDATE 카풀신청 SET 신청상태 = '거절' WHERE 신청번호 IN (514, 517, 522, 525, 529, 534, 538, 547, 557, 569, 571, 574, 586, 587, 600);
UPDATE 카풀신청 SET 신청상태 = '거절' WHERE 신청번호 IN (604, 616, 620, 623);
UPDATE 카풀게시글 SET 게시상태 = '마감' WHERE 게시글번호 IN (116, 119, 120, 122, 126, 129, 132, 135, 136, 138, 139, 142, 147, 148);

COMMIT;

/* --------------------------------------------------------------------------
   7. 확인
   -------------------------------------------------------------------------- */
SELECT '개인회원' 테이블, COUNT(*) 건수 FROM 개인회원 UNION ALL
SELECT '운전자', COUNT(*) FROM 운전자 UNION ALL
SELECT '탑승자', COUNT(*) FROM 탑승자 UNION ALL
SELECT '차량', COUNT(*) FROM 차량 UNION ALL
SELECT '카풀게시글', COUNT(*) FROM 카풀게시글 UNION ALL
SELECT '카풀신청', COUNT(*) FROM 카풀신청 UNION ALL
SELECT '신청상태이력', COUNT(*) FROM 신청상태이력;

SELECT object_name, object_type, status
  FROM user_objects
 WHERE object_name IN ('SP_신청_승인', 'TRG_마감_자동거절', 'TRG_신청상태_이력',
                       'TRG_게시글_검증', 'TRG_신청_마감확인')
 ORDER BY object_type, object_name;
