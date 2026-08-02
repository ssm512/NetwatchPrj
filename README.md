# NetWatch

통합 네트워크·서버·웹서비스 모니터링 시스템

Ping 기반 장비 상태 확인에 **HTTP GET 웹사이트 자동 점검**과 **의존 관계 기반 종합 장애 진단**을 결합해, 웹사이트 접속 불가 상황에서 네트워크 장애·서버 장애·웹서비스 자체 장애를 빠르게 구분한다. 중소 규모 환경에서 상용 NMS 없이 운영 가능한 것을 목표로 한다.

## 주요 기능

**1차: Ping 기반 모니터링**

- Spring Security 관리자 인증 (BCrypt, ADMIN 권한, 5회 실패 시 계정 잠금, 동시 세션 1개)
- 네트워크 장비·서버 등록/수정/삭제/조회
- Ping 자동 점검(기본 30초), Ping 로그 저장
- 장애(OPEN)/복구(CLOSED) 이력 관리, 카카오톡 장애·복구 알림(재시도 2회)
- 대시보드 장비 현황

**HTTP 모니터링 추가 (이번 버전)**

- 웹사이트 등록/수정/삭제/조회 — URL, 검사 주기, 타임아웃, 사용 여부 (WEB-01~04)
- 의존 관계 설정: 웹사이트→호스팅 서버 1대, 서버→상위 네트워크 장비 1대 (WEB-05~06)
- HTTP GET 자동 점검: 사이트별 검사 주기, 상태 코드·응답 시간(ms)·오류 유형 로그 저장 (WEB-07~10)
- 단계적 상태 전이 (WEB-11~13)
  - 1~2회 연속 실패: WARNING (잠정 경고, 알림 없음)
  - 3회 연속 실패: DOWN 확정 → 장애 생성 + 알림
  - DOWN에서 2회 연속 성공: UP 복구 → 장애 종료
- 종합 장애 진단 (DIAG-01~08): 웹/서버/상위 장비 상태 조합을 규칙 기반으로 판정, 진단 시점 상태 스냅샷·추정 원인·권장 조치를 이력으로 저장. Ping 결과는 120초 유효 시간 초과 시 UNKNOWN 처리
- 알림 확장 (NOTI-04~08): 웹사이트 장애/복구 개별 알림, 종합 진단 알림, 진단 변경 알림(변경 전후 포함). 동일 상태·동일 진단 유지 중 중복 발송 없음
- 화면: 대시보드 웹사이트 현황·종합 진단 표시(DASH-05~06), 웹사이트 장애 이력(INC-04), 진단 이력 필터 조회 — 기간/진단 코드/웹사이트별(INC-05)

### 종합 진단 코드

| 상태 조합 (네트워크/서버/웹) | 진단 코드 | 종합 상태 |
| --- | --- | --- |
| UP / UP / DOWN | WEB_SERVICE_FAILURE_SUSPECTED | DOWN |
| UP / DOWN / DOWN | SERVER_FAILURE_SUSPECTED | DOWN |
| DOWN / DOWN / DOWN | NETWORK_FAILURE_SUSPECTED | DOWN |
| DOWN / UP / DOWN | STATUS_CONFLICT | DOWN |
| 한쪽 Ping만 DOWN / 웹 UP | PING_BLOCKED_SUSPECTED | DEGRADED |
| UP / UP / UP | ALL_NORMAL | UP |

UNKNOWN 포함 조합(의존 관계 미설정, Ping 이력 없음·유효 시간 초과)은 웹 DOWN 시 STATUS_CONFLICT(판단 근거 부족)로 처리한다. 진단은 매 검사 후 평가하되 코드가 직전과 달라질 때만 저장·알림한다.

## 기술 스택

| 구분 | 기술 |
| --- | --- |
| Backend | Java 25, Spring Boot 4, Spring Security, MyBatis, PostgreSQL 18, Gradle |
| Frontend | Thymeleaf, Bootstrap 5, HTML/CSS/JavaScript |
| Monitoring | Spring Scheduler, ICMP Ping(InetAddress), java.net.http.HttpClient |
| Notification | Kakao API |
| Infra | Docker(docker-compose), AWS EC2, GNS3(장애 시연) |

## 프로젝트 구조

기능 우선(feature-first) 패키지 구조 — 새 기능은 독립 패키지로 추가된다.

```
com.ssm.netwatch
├── auth          # 로그인/관리자 계정 (Spring Security)
├── config        # SecurityConfig, SchedulerConfig, MyBatisConfig
├── common        # 전역 예외 처리, 모델 어드바이스
├── monitoring    # 장비 CRUD, Ping 점검(PingService), 대시보드
├── website       # 웹사이트 CRUD, HTTP GET 점검(HttpCheckService)
├── diagnosis     # 종합 장애 진단(DiagnosisService), 진단 이력 조회
├── incident      # 장비/웹사이트 장애 이력 관리
└── notification  # 카카오톡 발송, 장비/웹사이트 알림 이력
```

SQL 매퍼: `src/main/resources/mapper/<feature>/*.xml`
템플릿: `src/main/resources/templates/<feature>/*.html`

### 데이터베이스

DDL: `src/main/resources/static/NetWatch_PostgreSQL_DDL_MyBatis.sql`

- 1차: `users`, `devices`, `ping_logs`, `incidents`, `notifications` (+2차 예정: `snmp_profiles`, `metrics`, `interfaces`)
- HTTP 모니터링 확장(12번 구역, 증분 적용 가능): `websites`, `http_check_logs`, `website_incidents`, `diagnoses`, `website_notifications`, `devices.parent_device_id` 컬럼
- 기존 DB에는 12번 구역만 실행하면 데이터 유지 상태로 적용된다

## 실행 방법

1. `.env` 작성

```
DB_USERNAME=<db 사용자>
DB_PASSWORD=<db 비밀번호>
KAKAO_ACCESS_TOKEN=<카카오 액세스 토큰>
```

2. PostgreSQL 기동 (최초 기동 시 DDL 자동 적용, 포트 15432)

```
docker compose up -d
```

3. 애플리케이션 실행 후 `http://localhost:9090` 접속 (초기 계정: admin)

```
./gradlew bootRun
```

### 주요 설정 (`application.yaml`)

| 키 | 기본값 | 설명 |
| --- | --- | --- |
| `netwatch.monitoring.ping-interval-ms` | 30000 | Ping 점검 주기 |
| `netwatch.monitoring.http-check-interval-ms` | 10000 | HTTP 검사 스케줄러 폴링 주기. 사이트별 실제 검사 주기는 웹사이트 등록 화면의 검사 주기(초) |

## 장애 시연

GNS3 환경에서 상태 조합별 종합 진단·알림을 재현하는 절차는
[`NetWatch_통합장애_시연_체크리스트.md`](./NetWatch_통합장애_시연_체크리스트.md) 참고.
