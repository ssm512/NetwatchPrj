package com.ssm.netwatch.incident.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Incident {

    private Long incidentId;
    private Long deviceId;
    private String incidentStatus;   // OPEN, CLOSED
    private LocalDateTime startedAt;
    private LocalDateTime recoveredAt;
    private Long durationSeconds;
    private String reason;
    private LocalDateTime alertSentAt;
    private LocalDateTime recoveryAlertSentAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
