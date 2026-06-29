package com.ssm.netwatch.notification.domain;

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
public class Notification {

    private Long notificationId;
    private Long deviceId;
    private Long incidentId;
    private String notificationType;  // DOWN, RECOVERY
    private String message;
    private String sendStatus;        // SUCCESS, FAIL
    private LocalDateTime sentAt;
    private String errorMessage;
    private LocalDateTime createdAt;
}
