package com.ssm.netwatch.notification.service;

import com.ssm.netwatch.incident.domain.Incident;
import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.notification.domain.Notification;
import com.ssm.netwatch.notification.mapper.NotificationMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private static final int MAX_RETRY = 2;
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final NotificationMapper notificationMapper;
    private final KakaoTalkClient kakaoTalkClient;

    public void sendDownAlert(Device device, Incident incident) {
        String message = buildDownMessage(device, incident);
        send(device.getDeviceId(), incident.getIncidentId(), "DOWN", message);
    }

    public void sendRecoveryAlert(Device device, Incident incident) {
        String message = buildRecoveryMessage(device, incident);
        send(device.getDeviceId(), incident.getIncidentId(), "RECOVERY", message);
    }

    private void send(Long deviceId, Long incidentId, String type, String message) {
        boolean success = false;
        String errorMessage = null;

        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            success = kakaoTalkClient.send(message);
            if (success) {
                break;
            }
            log.warn("카카오톡 전송 실패 ({}/{}회) - type: {}, deviceId: {}", attempt, MAX_RETRY, type, deviceId);
        }

        if (!success) {
            errorMessage = "최대 재시도 횟수(" + MAX_RETRY + "회) 초과";
            log.error("카카오톡 전송 최종 실패 - type: {}, deviceId: {}", type, deviceId);
        }

        Notification notification = Notification.builder()
                .deviceId(deviceId)
                .incidentId(incidentId)
                .notificationType(type)
                .message(message)
                .sendStatus(success ? "SUCCESS" : "FAIL")
                .sentAt(success ? LocalDateTime.now() : null)
                .errorMessage(errorMessage)
                .build();

        notificationMapper.insert(notification);
    }

    private String buildDownMessage(Device device, Incident incident) {
        return "[NetWatch] 장애 발생\n" +
               "장비명: " + device.getDeviceName() + "\n" +
               "IP: " + device.getIpAddress() + "\n" +
               "유형: " + device.getDeviceType() + "\n" +
               "발생시각: " + incident.getStartedAt().format(FORMATTER);
    }

    private String buildRecoveryMessage(Device device, Incident incident) {
        long minutes = incident.getDurationSeconds() / 60;
        long seconds = incident.getDurationSeconds() % 60;

        return "[NetWatch] 장애 복구\n" +
               "장비명: " + device.getDeviceName() + "\n" +
               "IP: " + device.getIpAddress() + "\n" +
               "복구시각: " + incident.getRecoveredAt().format(FORMATTER) + "\n" +
               "지속시간: " + minutes + "분 " + seconds + "초";
    }

    public List<Notification> findAll() {
        return notificationMapper.findAll();
    }

    public List<Notification> findByDeviceId(Long deviceId) {
        return notificationMapper.findByDeviceId(deviceId);
    }
}
