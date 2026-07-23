package com.ssm.netwatch.notification.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 장애 관련 알림(카카오톡 발송) 이력을 나타내는 도메인 클래스.
 *
 * <p>NOTIFICATIONS 테이블과 1:1 대응. 발송 "시도"마다 1건이 기록되며,
 * 실패한 발송도 남긴다 — 알림 누락 여부를 추적하려면 실패 이력이 필수다.
 *
 * <p>[학습 포인트 - FK 정책]
 * incidentId의 FK는 ON DELETE SET NULL: 장애 이력이 삭제돼도
 * 알림 이력은 남기되 연결만 끊는다. 반면 deviceId는 ON DELETE RESTRICT라
 * 알림 이력이 있는 장비는 삭제할 수 없다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    private Long notificationId;      // PK (BIGSERIAL 자동 증가)
    private Long deviceId;            // FK → DEVICES.device_id (알림 대상 장비)
    private Long incidentId;          // FK → INCIDENTS.incident_id (관련 장애, SET NULL 가능)
    private String notificationType;  // DOWN(장애 발생), RECOVERY(복구)
    private String message;           // 실제 발송한 메시지 본문 (감사/재확인용으로 원문 보존)
    private String sendStatus;        // SUCCESS, FAIL — 재시도까지 모두 실패하면 FAIL
    private LocalDateTime sentAt;     // 발송 성공 시각, 실패 시 null
    private String errorMessage;     // 발송 실패 시 오류 메시지
    private LocalDateTime createdAt; // 행 생성 시각
}
