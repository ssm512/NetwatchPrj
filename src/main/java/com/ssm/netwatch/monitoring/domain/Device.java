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
public class Device {

    private Long deviceId;
    private String deviceName;
    private String ipAddress;
    private String deviceType;   // SERVER, ROUTER, SWITCH, FIREWALL
    private String location;
    private String description;
    private String status;       // UP, DOWN, UNKNOWN
    private int failCount;
    private int successCount;
    private boolean enabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
