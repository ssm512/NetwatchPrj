package com.ssm.netwatch.incident.service;

import com.ssm.netwatch.incident.domain.Incident;
import com.ssm.netwatch.incident.mapper.IncidentMapper;
import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class IncidentService {

    private final IncidentMapper incidentMapper;
    private final NotificationService notificationService;

    /**
     * 장비 DOWN 감지 시 호출 — OPEN 상태 장애가 없을 때만 신규 생성
     */
    public Incident handleDeviceDown(Device device) {
        Incident existing = incidentMapper.findOpenByDeviceId(device.getDeviceId());
        if (existing != null) {
            return existing;  // 이미 OPEN 장애 존재
        }

        Incident incident = Incident.builder()
                .deviceId(device.getDeviceId())
                .incidentStatus("OPEN")
                .startedAt(LocalDateTime.now())
                .reason("Ping 응답 없음")
                .build();

        incidentMapper.insert(incident);
        log.info("장애 생성 - 장비: {} (incidentId: {})", device.getDeviceName(), incident.getIncidentId());

        notificationService.sendDownAlert(device, incident);
        return incident;
    }

    /**
     * 장비 복구 감지 시 호출 — OPEN 장애를 CLOSED로 처리
     */
    public void handleDeviceRecovered(Device device) {
        Incident incident = incidentMapper.findOpenByDeviceId(device.getDeviceId());
        if (incident == null) {
            return;  // 처리할 OPEN 장애 없음
        }

        LocalDateTime recoveredAt = LocalDateTime.now();
        long durationSeconds = ChronoUnit.SECONDS.between(incident.getStartedAt(), recoveredAt);

        incident.setIncidentStatus("CLOSED");
        incident.setRecoveredAt(recoveredAt);
        incident.setDurationSeconds(durationSeconds);

        incidentMapper.close(incident);
        log.info("장애 복구 - 장비: {} (incidentId: {}, 지속: {}초)", device.getDeviceName(), incident.getIncidentId(), durationSeconds);

        notificationService.sendRecoveryAlert(device, incident);
    }

    public List<Incident> findAll() {
        return incidentMapper.findAll();
    }

    public List<Incident> findByDeviceId(Long deviceId) {
        return incidentMapper.findByDeviceId(deviceId);
    }
}
