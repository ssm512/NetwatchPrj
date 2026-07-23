package com.ssm.netwatch.incident.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 장비 장애(다운/복구) 이력을 나타내는 도메인 클래스.
 *
 * <p>INCIDENTS 테이블과 1:1 대응. 장애의 생명주기는
 * OPEN(발생) → CLOSED(복구) 두 상태만 갖는 단순한 상태 머신이다.
 * 장비당 OPEN 장애는 동시에 최대 1건만 존재하도록 서비스 로직에서 보장한다
 * (IncidentService.handleDeviceDown의 중복 생성 방지 로직).
 *
 * <p>[학습 포인트 - null이 상태를 표현하는 필드들]
 * recoveredAt, durationSeconds, alertSentAt 등은 해당 사건이
 * "아직 일어나지 않았음"을 null로 표현한다. 그래서 durationSeconds도
 * 기본형 long이 아닌 래퍼 타입 Long이다(기본형은 null 불가).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Incident {

    private Long incidentId;         // PK (BIGSERIAL 자동 증가)
    private Long deviceId;           // FK → DEVICES.device_id (장애가 발생한 장비)
    private String incidentStatus;   // OPEN, CLOSED
    private LocalDateTime startedAt;         // 장애 발생 시각
    private LocalDateTime recoveredAt;       // 장애 복구 시각 (CLOSED 시에만 설정)
    private Long durationSeconds;            // 장애 지속 시간(초) (CLOSED 시에만 설정)
    private String reason;                   // 장애 사유 (예: Ping 응답 없음)
    private LocalDateTime alertSentAt;        // 장애 발생 알림 발송 시각 (발송 성공 시 기록)
    private LocalDateTime recoveryAlertSentAt; // 장애 복구 알림 발송 시각 (발송 성공 시 기록)
    private LocalDateTime createdAt;         // 행 생성 시각
    private LocalDateTime updatedAt;         // 행 수정 시각
}
