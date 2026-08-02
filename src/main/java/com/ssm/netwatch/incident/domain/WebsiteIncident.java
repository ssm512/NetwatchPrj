package com.ssm.netwatch.incident.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 웹사이트 장애 발생/복구 이력을 나타내는 도메인 클래스. (INC-04)
 *
 * <p>WEBSITE_INCIDENTS 테이블과 1:1 대응. Incident와 같은 구조이며
 * 대상만 장비 대신 웹사이트인 별도 이력이다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WebsiteIncident {

    private Long websiteIncidentId;            // PK (BIGSERIAL 자동 증가)
    private Long websiteId;                    // 장애 발생 웹사이트 ID
    private String incidentStatus;             // OPEN(진행 중), CLOSED(복구 완료)
    private LocalDateTime startedAt;           // 장애 발생 시각 (DOWN 확정 시각)
    private LocalDateTime recoveredAt;         // 복구 시각 (CLOSED 시점에 기록)
    private Long durationSeconds;              // 장애 지속 시간(초)
    private String reason;                     // 장애 사유 (예: HTTP 3회 연속 실패)
    private LocalDateTime alertSentAt;         // 장애 알림 발송 시각
    private LocalDateTime recoveryAlertSentAt; // 복구 알림 발송 시각
    private LocalDateTime createdAt;           // 생성 시각
    private LocalDateTime updatedAt;           // 마지막 수정 시각
}
