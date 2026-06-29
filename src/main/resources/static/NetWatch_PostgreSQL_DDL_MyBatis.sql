-- =========================================================
-- NetWatch PostgreSQL DDL
-- 기준 문서: NetWatch ERD 설계서 / 테이블 정의서 MyBatis 기준
-- DBMS: PostgreSQL
-- 개발 방식: Spring Boot + MyBatis
-- =========================================================

-- =========================================================
-- 0. 기존 테이블 삭제
-- =========================================================
DROP TABLE IF EXISTS notifications CASCADE;
DROP TABLE IF EXISTS interfaces CASCADE;
DROP TABLE IF EXISTS metrics CASCADE;
DROP TABLE IF EXISTS snmp_profiles CASCADE;
DROP TABLE IF EXISTS incidents CASCADE;
DROP TABLE IF EXISTS ping_logs CASCADE;
DROP TABLE IF EXISTS devices CASCADE;
DROP TABLE IF EXISTS users CASCADE;

-- =========================================================
-- 1. USERS
-- 관리자 계정 정보를 저장하는 테이블
-- =========================================================
CREATE TABLE users (
    user_id     BIGSERIAL PRIMARY KEY,
    login_id    VARCHAR(50)  NOT NULL,
    password    VARCHAR(255) NOT NULL,
    user_name   VARCHAR(50)  NOT NULL,
    role        VARCHAR(20)  NOT NULL,
    enabled           BOOLEAN      NOT NULL DEFAULT TRUE,
    login_fail_count  INT          NOT NULL DEFAULT 0,
    account_locked    BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP,

    CONSTRAINT uk_users_login_id UNIQUE (login_id),
    CONSTRAINT ck_users_role CHECK (role IN ('ADMIN')),
    CONSTRAINT ck_users_login_fail_count CHECK (login_fail_count >= 0)
);

COMMENT ON TABLE users IS '관리자 계정 정보를 저장하는 테이블';
COMMENT ON COLUMN users.user_id IS '관리자 고유번호';
COMMENT ON COLUMN users.login_id IS '로그인 ID';
COMMENT ON COLUMN users.password IS '암호화된 비밀번호';
COMMENT ON COLUMN users.user_name IS '관리자명';
COMMENT ON COLUMN users.role IS '권한: ADMIN';
COMMENT ON COLUMN users.enabled IS '사용 여부';
COMMENT ON COLUMN users.login_fail_count IS '연속 로그인 실패 횟수';
COMMENT ON COLUMN users.account_locked IS '계정 잠금 여부 (5회 실패 시 TRUE)';
COMMENT ON COLUMN users.created_at IS '등록일시';
COMMENT ON COLUMN users.updated_at IS '수정일시';

-- =========================================================
-- 2. DEVICES
-- 모니터링 대상 장비 정보를 저장하는 테이블
-- =========================================================
CREATE TABLE devices (
    device_id      BIGSERIAL PRIMARY KEY,
    device_name    VARCHAR(100) NOT NULL,
    ip_address     VARCHAR(50)  NOT NULL,
    device_type    VARCHAR(30)  NOT NULL,
    location       VARCHAR(100),
    description    TEXT,
    status         VARCHAR(20)  NOT NULL DEFAULT 'UNKNOWN',
    fail_count     INT          NOT NULL DEFAULT 0,
    success_count  INT          NOT NULL DEFAULT 0,
    enabled        BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP,

    CONSTRAINT uk_devices_ip_address UNIQUE (ip_address),
    CONSTRAINT ck_devices_type CHECK (device_type IN ('SERVER', 'ROUTER', 'SWITCH', 'FIREWALL')),
    CONSTRAINT ck_devices_status CHECK (status IN ('UP', 'DOWN', 'UNKNOWN')),
    CONSTRAINT ck_devices_fail_count CHECK (fail_count >= 0),
    CONSTRAINT ck_devices_success_count CHECK (success_count >= 0)
);

COMMENT ON TABLE devices IS '모니터링 대상 장비 정보를 저장하는 테이블';
COMMENT ON COLUMN devices.device_id IS '장비 고유번호';
COMMENT ON COLUMN devices.device_name IS '장비명';
COMMENT ON COLUMN devices.ip_address IS '장비 IP 주소';
COMMENT ON COLUMN devices.device_type IS 'SERVER/ROUTER/SWITCH/FIREWALL';
COMMENT ON COLUMN devices.location IS '설치 위치';
COMMENT ON COLUMN devices.description IS '장비 설명';
COMMENT ON COLUMN devices.status IS 'UP/DOWN/UNKNOWN';
COMMENT ON COLUMN devices.fail_count IS '연속 Ping 실패 횟수';
COMMENT ON COLUMN devices.success_count IS '연속 Ping 성공 횟수';
COMMENT ON COLUMN devices.enabled IS '모니터링 사용 여부';
COMMENT ON COLUMN devices.created_at IS '등록일시';
COMMENT ON COLUMN devices.updated_at IS '수정일시';

-- =========================================================
-- 3. PING_LOGS
-- Ping 수행 결과와 응답시간을 저장하는 로그 테이블
-- =========================================================
CREATE TABLE ping_logs (
    ping_log_id      BIGSERIAL PRIMARY KEY,
    device_id        BIGINT    NOT NULL,
    is_success       BOOLEAN   NOT NULL,
    response_time_ms INT,
    checked_at       TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    error_message    TEXT,

    CONSTRAINT fk_ping_logs_device
        FOREIGN KEY (device_id)
        REFERENCES devices(device_id),

    CONSTRAINT ck_ping_logs_response_time
        CHECK (response_time_ms IS NULL OR response_time_ms >= 0)
);

COMMENT ON TABLE ping_logs IS 'Ping 수행 결과와 응답시간을 저장하는 로그 테이블';
COMMENT ON COLUMN ping_logs.ping_log_id IS 'Ping 로그 고유번호';
COMMENT ON COLUMN ping_logs.device_id IS '장비 고유번호';
COMMENT ON COLUMN ping_logs.is_success IS 'Ping 성공 여부';
COMMENT ON COLUMN ping_logs.response_time_ms IS '응답시간(ms)';
COMMENT ON COLUMN ping_logs.checked_at IS '체크일시';
COMMENT ON COLUMN ping_logs.error_message IS '오류 메시지';

-- =========================================================
-- 4. INCIDENTS
-- 장애 발생 및 복구 이력을 저장하는 테이블
-- =========================================================
CREATE TABLE incidents (
    incident_id            BIGSERIAL PRIMARY KEY,
    device_id              BIGINT       NOT NULL,
    incident_status        VARCHAR(20)  NOT NULL DEFAULT 'OPEN',
    started_at             TIMESTAMP    NOT NULL,
    recovered_at           TIMESTAMP,
    duration_seconds       BIGINT,
    reason                 VARCHAR(255),
    alert_sent_at          TIMESTAMP,
    recovery_alert_sent_at TIMESTAMP,
    created_at             TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at             TIMESTAMP,

    CONSTRAINT fk_incidents_device
        FOREIGN KEY (device_id)
        REFERENCES devices(device_id),

    CONSTRAINT ck_incidents_status CHECK (incident_status IN ('OPEN', 'CLOSED')),
    CONSTRAINT ck_incidents_duration CHECK (duration_seconds IS NULL OR duration_seconds >= 0),
    CONSTRAINT ck_incidents_recovered_after_started CHECK (
        recovered_at IS NULL OR recovered_at >= started_at
    )
);

COMMENT ON TABLE incidents IS '장애 발생 및 복구 이력을 저장하는 테이블';
COMMENT ON COLUMN incidents.incident_id IS '장애 고유번호';
COMMENT ON COLUMN incidents.device_id IS '장비 고유번호';
COMMENT ON COLUMN incidents.incident_status IS 'OPEN/CLOSED';
COMMENT ON COLUMN incidents.started_at IS '장애 발생일시';
COMMENT ON COLUMN incidents.recovered_at IS '복구일시';
COMMENT ON COLUMN incidents.duration_seconds IS '장애 지속시간(초)';
COMMENT ON COLUMN incidents.reason IS '장애 사유';
COMMENT ON COLUMN incidents.alert_sent_at IS '장애 알림 발송일시';
COMMENT ON COLUMN incidents.recovery_alert_sent_at IS '복구 알림 발송일시';
COMMENT ON COLUMN incidents.created_at IS '생성일시';
COMMENT ON COLUMN incidents.updated_at IS '수정일시';

-- 장애 중복 생성을 방지하기 위한 부분 유니크 인덱스
-- 동일 장비에 대해 OPEN 상태 장애는 1개만 허용
CREATE UNIQUE INDEX uk_incidents_one_open_per_device
ON incidents(device_id)
WHERE incident_status = 'OPEN';

-- =========================================================
-- 5. NOTIFICATIONS
-- 카카오톡 알림 발송 이력을 저장하는 테이블
-- =========================================================
CREATE TABLE notifications (
    notification_id   BIGSERIAL PRIMARY KEY,
    device_id         BIGINT       NOT NULL,
    incident_id       BIGINT,
    notification_type VARCHAR(20)  NOT NULL,
    message           TEXT         NOT NULL,
    send_status       VARCHAR(20)  NOT NULL,
    sent_at           TIMESTAMP,
    error_message     TEXT,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_notifications_device
        FOREIGN KEY (device_id)
        REFERENCES devices(device_id),

    CONSTRAINT fk_notifications_incident
        FOREIGN KEY (incident_id)
        REFERENCES incidents(incident_id),

    CONSTRAINT ck_notifications_type CHECK (notification_type IN ('DOWN', 'RECOVERY')),
    CONSTRAINT ck_notifications_send_status CHECK (send_status IN ('SUCCESS', 'FAIL'))
);

COMMENT ON TABLE notifications IS '카카오톡 알림 발송 이력을 저장하는 테이블';
COMMENT ON COLUMN notifications.notification_id IS '알림 고유번호';
COMMENT ON COLUMN notifications.device_id IS '장비 고유번호';
COMMENT ON COLUMN notifications.incident_id IS '장애 고유번호';
COMMENT ON COLUMN notifications.notification_type IS 'DOWN/RECOVERY';
COMMENT ON COLUMN notifications.message IS '알림 메시지';
COMMENT ON COLUMN notifications.send_status IS 'SUCCESS/FAIL';
COMMENT ON COLUMN notifications.sent_at IS '발송일시';
COMMENT ON COLUMN notifications.error_message IS '발송 실패 메시지';
COMMENT ON COLUMN notifications.created_at IS '생성일시';

-- =========================================================
-- 6. SNMP_PROFILES
-- SNMP 접속 프로파일 정보를 저장하는 테이블
-- 2차 고도화 대상
-- =========================================================
CREATE TABLE snmp_profiles (
    profile_id    BIGSERIAL PRIMARY KEY,
    device_id     BIGINT       NOT NULL,
    snmp_version  VARCHAR(10)  NOT NULL,
    community     VARCHAR(100),
    port          INT          NOT NULL DEFAULT 161,
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP,

    CONSTRAINT fk_snmp_profiles_device
        FOREIGN KEY (device_id)
        REFERENCES devices(device_id),

    CONSTRAINT uk_snmp_profiles_device UNIQUE (device_id),
    CONSTRAINT ck_snmp_profiles_version CHECK (snmp_version IN ('v2c', 'v3')),
    CONSTRAINT ck_snmp_profiles_port CHECK (port > 0 AND port <= 65535)
);

COMMENT ON TABLE snmp_profiles IS 'SNMP 접속 프로파일 정보를 저장하는 테이블';
COMMENT ON COLUMN snmp_profiles.profile_id IS 'SNMP 프로파일 고유번호';
COMMENT ON COLUMN snmp_profiles.device_id IS '장비 고유번호';
COMMENT ON COLUMN snmp_profiles.snmp_version IS 'v2c/v3';
COMMENT ON COLUMN snmp_profiles.community IS 'SNMP community';
COMMENT ON COLUMN snmp_profiles.port IS 'SNMP 포트';
COMMENT ON COLUMN snmp_profiles.enabled IS '사용 여부';
COMMENT ON COLUMN snmp_profiles.created_at IS '등록일시';
COMMENT ON COLUMN snmp_profiles.updated_at IS '수정일시';

-- =========================================================
-- 7. METRICS
-- 2차 고도화 단계의 SNMP 기반 장비 자원 지표 저장 테이블
-- =========================================================
CREATE TABLE metrics (
    metric_id     BIGSERIAL PRIMARY KEY,
    device_id     BIGINT         NOT NULL,
    metric_type   VARCHAR(30)    NOT NULL,
    metric_value  NUMERIC(10,2)  NOT NULL,
    unit          VARCHAR(20),
    collected_at  TIMESTAMP      NOT NULL,

    CONSTRAINT fk_metrics_device
        FOREIGN KEY (device_id)
        REFERENCES devices(device_id),

    CONSTRAINT ck_metrics_type CHECK (metric_type IN ('CPU', 'MEMORY', 'DISK')),
    CONSTRAINT ck_metrics_value CHECK (metric_value >= 0)
);

COMMENT ON TABLE metrics IS '2차 고도화 단계의 SNMP 기반 장비 자원 지표 저장 테이블';
COMMENT ON COLUMN metrics.metric_id IS '지표 고유번호';
COMMENT ON COLUMN metrics.device_id IS '장비 고유번호';
COMMENT ON COLUMN metrics.metric_type IS 'CPU/MEMORY/DISK';
COMMENT ON COLUMN metrics.metric_value IS '지표 값';
COMMENT ON COLUMN metrics.unit IS '단위: %, MB 등';
COMMENT ON COLUMN metrics.collected_at IS '수집일시';

-- =========================================================
-- 8. INTERFACES
-- 2차 고도화 단계의 SNMP 인터페이스 트래픽 지표 저장 테이블
-- =========================================================
CREATE TABLE interfaces (
    interface_id    BIGSERIAL PRIMARY KEY,
    device_id       BIGINT        NOT NULL,
    interface_name  VARCHAR(100)  NOT NULL,
    admin_status    VARCHAR(20),
    oper_status     VARCHAR(20),
    in_octets       BIGINT,
    out_octets      BIGINT,
    in_errors       BIGINT,
    out_errors      BIGINT,
    collected_at    TIMESTAMP     NOT NULL,

    CONSTRAINT fk_interfaces_device
        FOREIGN KEY (device_id)
        REFERENCES devices(device_id),

    CONSTRAINT ck_interfaces_in_octets CHECK (in_octets IS NULL OR in_octets >= 0),
    CONSTRAINT ck_interfaces_out_octets CHECK (out_octets IS NULL OR out_octets >= 0),
    CONSTRAINT ck_interfaces_in_errors CHECK (in_errors IS NULL OR in_errors >= 0),
    CONSTRAINT ck_interfaces_out_errors CHECK (out_errors IS NULL OR out_errors >= 0)
);

COMMENT ON TABLE interfaces IS '2차 고도화 단계의 SNMP 인터페이스 트래픽 지표 저장 테이블';
COMMENT ON COLUMN interfaces.interface_id IS '인터페이스 지표 고유번호';
COMMENT ON COLUMN interfaces.device_id IS '장비 고유번호';
COMMENT ON COLUMN interfaces.interface_name IS '인터페이스명';
COMMENT ON COLUMN interfaces.admin_status IS '관리 상태';
COMMENT ON COLUMN interfaces.oper_status IS '운영상태';
COMMENT ON COLUMN interfaces.in_octets IS '수신 바이트';
COMMENT ON COLUMN interfaces.out_octets IS '송신 바이트';
COMMENT ON COLUMN interfaces.in_errors IS '수신 오류';
COMMENT ON COLUMN interfaces.out_errors IS '송신 오류';
COMMENT ON COLUMN interfaces.collected_at IS '수집일시';

-- =========================================================
-- 9. 조회 성능 개선용 인덱스
-- =========================================================
CREATE INDEX idx_ping_logs_device_checked
ON ping_logs(device_id, checked_at DESC);

CREATE INDEX idx_incidents_device_started
ON incidents(device_id, started_at DESC);

CREATE INDEX idx_notifications_incident
ON notifications(incident_id);

CREATE INDEX idx_notifications_device_created
ON notifications(device_id, created_at DESC);

CREATE INDEX idx_metrics_device_collected
ON metrics(device_id, collected_at DESC);

CREATE INDEX idx_interfaces_device_collected
ON interfaces(device_id, collected_at DESC);

-- =========================================================
-- 10. 초기 관리자 계정 예시
-- 실제 개발 시 password에는 BCrypt 해시 값을 저장하는 것을 권장
-- =========================================================
-- INSERT INTO users (
--     login_id,
--     password,
--     user_name,
--     role
-- ) VALUES (
--     'admin',
--     '$2a$10$replace_with_bcrypt_hash',
--     '관리자',
--     'ADMIN'
-- );

-- =========================================================
-- 11. 장비 테스트 데이터 예시
-- =========================================================
-- INSERT INTO devices (
--     device_name,
--     ip_address,
--     device_type,
--     location,
--     description
-- ) VALUES
-- ('GNS3-Router-01', '192.168.10.1', 'ROUTER', 'GNS3 Lab', 'GNS3 시연용 라우터'),
-- ('GNS3-Ubuntu-01', '192.168.10.10', 'SERVER', 'GNS3 Lab', 'GNS3 시연용 Ubuntu 서버');
