package com.ssm.netwatch.monitoring.domain;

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
public class PingLog {

    private Long pingLogId;
    private Long deviceId;
    private boolean success;
    private Integer responseTimeMs;
    private LocalDateTime checkedAt;
    private String errorMessage;
}
