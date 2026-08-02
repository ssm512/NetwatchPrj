package com.ssm.netwatch.notification.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 웹사이트 개별 알림 및 종합 진단 알림 발송 이력을 나타내는 도메인 클래스. (NOTI-04~08)
 *
 * <p>WEBSITE_NOTIFICATIONS 테이블과 1:1 대응. Notification과 같은 구조이며
 * 대상이 웹사이트이고 진단 알림 유형(DIAGNOSIS, DIAGNOSIS_CHANGE)이 추가된다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebsiteNotification {

    private Long websiteNotificationId; // PK (BIGSERIAL 자동 증가)
    private Long websiteId;             // 대상 웹사이트 ID
    private Long websiteIncidentId;     // 관련 웹사이트 장애 ID (없으면 null)
    private Long diagnosisId;           // 관련 종합 진단 ID (진단 알림인 경우)
    private String notificationType;    // DOWN, RECOVERY, DIAGNOSIS, DIAGNOSIS_CHANGE
    private String message;             // 발송한 메시지 내용
    private String sendStatus;          // SUCCESS, FAIL
    private LocalDateTime sentAt;       // 발송 성공 시각 (실패 시 null)
    private String errorMessage;        // 발송 실패 메시지
    private LocalDateTime createdAt;    // 생성 시각
}
