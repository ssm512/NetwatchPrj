package com.ssm.netwatch.monitoring.service;

import com.ssm.netwatch.incident.service.IncidentService;
import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.monitoring.domain.PingLog;
import com.ssm.netwatch.monitoring.mapper.DeviceMapper;
import com.ssm.netwatch.monitoring.mapper.PingLogMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.net.InetAddress;
import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PingService {

    private static final int PING_TIMEOUT_MS = 1000;

    private final DeviceMapper deviceMapper;
    private final PingLogMapper pingLogMapper;
    private final IncidentService incidentService;

    @Scheduled(fixedDelayString = "${netwatch.monitoring.ping-interval-ms:30000}")
    public void pingAllDevices() {
        List<Device> devices = deviceMapper.findAllEnabled();
        for (Device device : devices) {
            pingDevice(device);
        }
    }

    private void pingDevice(Device device) {
        long startTime = System.currentTimeMillis();
        boolean isSuccess = false;
        Integer responseTimeMs = null;
        String errorMessage = null;

        try {
            InetAddress address = InetAddress.getByName(device.getIpAddress());
            isSuccess = address.isReachable(PING_TIMEOUT_MS);
            responseTimeMs = (int) (System.currentTimeMillis() - startTime);
        } catch (Exception e) {
            errorMessage = e.getMessage();
            log.warn("Ping 실패 - 장비: {} ({}), 오류: {}", device.getDeviceName(), device.getIpAddress(), e.getMessage());
        }

        savePingLog(device.getDeviceId(), isSuccess, responseTimeMs, errorMessage);
        updateDeviceStatus(device, isSuccess);
    }

    private void savePingLog(Long deviceId, boolean isSuccess, Integer responseTimeMs, String errorMessage) {
        PingLog pingLog = PingLog.builder()
                .deviceId(deviceId)
                .success(isSuccess)
                .responseTimeMs(responseTimeMs)
                .checkedAt(LocalDateTime.now())
                .errorMessage(errorMessage)
                .build();
        pingLogMapper.insert(pingLog);
    }

    private void updateDeviceStatus(Device device, boolean isSuccess) {
        String prevStatus = device.getStatus();
        int failCount;
        int successCount;
        String newStatus;

        if (isSuccess) {
            failCount = 0;
            successCount = device.getSuccessCount() + 1;
            newStatus = "UP";
        } else {
            failCount = device.getFailCount() + 1;
            successCount = 0;
            newStatus = "DOWN";
        }

        deviceMapper.updatePingResult(device.getDeviceId(), failCount, successCount, newStatus);

        // 상태 변경 시 장애/복구 처리
        if (!prevStatus.equals(newStatus)) {
            log.info("장비 상태 변경 - {}: {} → {}", device.getDeviceName(), prevStatus, newStatus);
            if ("DOWN".equals(newStatus)) {
                incidentService.handleDeviceDown(device);
            } else if ("UP".equals(newStatus)) {
                incidentService.handleDeviceRecovered(device);
            }
        }
    }
}
