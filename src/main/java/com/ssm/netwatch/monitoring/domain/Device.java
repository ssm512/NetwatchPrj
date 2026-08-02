package com.ssm.netwatch.monitoring.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 모니터링 대상 장비를 나타내는 도메인 클래스.
 *
 * <p>DEVICES 테이블과 1:1 대응. Ping 점검의 대상이자 결과(상태/횟수)의
 * 저장소 역할을 겸한다 — 현재 상태는 이 객체에, 개별 점검 이력은 PingLog에 쌓인다.
 *
 * <p>[학습 포인트 - Lombok]
 * - {@code @Getter}/{@code @Setter}: 전 필드의 getter/setter 자동 생성.
 *   setter가 필요한 이유: 컨트롤러에서 폼 데이터 바인딩(@ModelAttribute) 시
 *   스프링이 setter를 호출해 값을 채우기 때문.
 * - {@code @NoArgsConstructor}: 기본 생성자. MyBatis 결과 매핑과
 *   폼 바인딩(new Device() 후 setter 호출) 양쪽에 필요하다.
 * - {@code @AllArgsConstructor} + {@code @Builder}: 빌더 패턴 지원.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Device {

    private Long deviceId;       // PK (BIGSERIAL 자동 증가)
    private String deviceName;   // 장비 이름 (예: web-server-01)
    private String ipAddress;    // Ping 대상 IP 주소
    private String deviceType;   // SERVER, ROUTER, SWITCH, FIREWALL
    private String location;     // 설치 위치 (예: IDC 3층 랙 A-12)
    private String description;  // 비고/설명 (선택 입력)
    private Long parentDeviceId; // 상위 네트워크 장비 ID (서버→상위 장비 단일 의존 관계, 미연결 시 null)
    private String status;       // UP, DOWN, UNKNOWN — UNKNOWN은 등록 직후 아직 점검 전 상태
    private int failCount;       // 연속 Ping 실패 횟수 (성공 시 0으로 초기화)
    private int successCount;    // 연속 Ping 성공 횟수 (실패 시 0으로 초기화)
    private boolean enabled;     // 모니터링(Ping 점검) 대상 여부 — false면 점검 대상에서 제외
    private LocalDateTime createdAt; // 등록 시각
    private LocalDateTime updatedAt; // 마지막 수정 시각
}
