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

/**
 * 장애 발생/복구 알림을 생성하고 발송하는 서비스.
 *
 * <p>역할 분담: 이 서비스는 "메시지 내용 구성 + 재시도 정책 + 이력 저장"을
 * 담당하고, 실제 카카오 API 호출은 KakaoTalkClient에 위임한다.
 * 이렇게 나누면 나중에 발송 채널(이메일, Slack 등)이 추가돼도
 * 정책/이력 코드는 재사용할 수 있다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    /** 발송 실패 시 최대 시도 횟수(첫 시도 포함 2회). 초과 시 FAIL로 확정한다. */
    private static final int MAX_RETRY = 2;

    /**
     * 메시지에 표시할 시각 포맷 (예: 2026-07-08 14:30:00).
     * DateTimeFormatter는 불변(immutable)·스레드 세이프라서
     * static final 상수로 공유해도 안전하다.
     */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final NotificationMapper notificationMapper;
    private final KakaoTalkClient kakaoTalkClient;

    /**
     * 장애 발생(DOWN) 알림을 발송한다.
     *
     * <p>IncidentService.handleDeviceDown()에서 장애 기록 직후 호출된다.
     *
     * @param device   대상 장비
     * @param incident 발생한 장애 정보
     */
    public void sendDownAlert(Device device, Incident incident) {
        String message = buildDownMessage(device, incident);
        send(device.getDeviceId(), incident.getIncidentId(), "DOWN", message);
    }

    /**
     * 장애 복구(RECOVERY) 알림을 발송한다.
     *
     * <p>IncidentService.handleDeviceRecovered()에서 장애 종료 직후 호출된다.
     *
     * @param device   대상 장비
     * @param incident 복구된 장애 정보
     */
    public void sendRecoveryAlert(Device device, Incident incident) {
        String message = buildRecoveryMessage(device, incident);
        send(device.getDeviceId(), incident.getIncidentId(), "RECOVERY", message);
    }

    /**
     * 카카오톡 메시지를 전송하고, 실패 시 최대 재시도 횟수만큼 재시도한 뒤
     * 최종 발송 결과를 알림 이력으로 저장한다.
     *
     * <p>DOWN/RECOVERY 공통 발송 로직을 private 메서드로 모아
     * 중복을 제거했다(공개 API는 sendDownAlert/sendRecoveryAlert 두 개만).
     *
     * @param deviceId   대상 장비 ID
     * @param incidentId 관련 장애 ID
     * @param type       알림 유형 (DOWN, RECOVERY)
     * @param message    전송할 메시지 내용
     */
    private void send(Long deviceId, Long incidentId, String type, String message) {
        boolean success = false;
        String errorMessage = null;

        // 실패 시 MAX_RETRY 횟수만큼 재시도, 성공하면 즉시 종료
        // (요구사항: 재시도 최대 2회, 최종 실패 시 FAIL 상태 기록)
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

        // 성공/실패 여부와 관계없이 발송 시도 결과를 이력으로 남김
        // 삼항 연산자(조건 ? A : B)로 성공 여부에 따라 값을 분기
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

    /**
     * 장애 발생 알림 메시지를 생성한다.
     *
     * <p>줄바꿈(\n)으로 항목을 구분하는 일반 텍스트 형식.
     * 카카오톡 텍스트 템플릿에 그대로 담기며, JSON 이스케이프는
     * KakaoTalkClient에서 처리한다.
     *
     * @param device   대상 장비
     * @param incident 발생한 장애 정보
     * @return 발송할 메시지 문자열
     */
    private String buildDownMessage(Device device, Incident incident) {
        return "[NetWatch] 장애 발생\n" +
               "장비명: " + device.getDeviceName() + "\n" +
               "IP: " + device.getIpAddress() + "\n" +
               "유형: " + device.getDeviceType() + "\n" +
               "발생시각: " + incident.getStartedAt().format(FORMATTER);
    }

    /**
     * 장애 복구 알림 메시지를 생성한다.
     *
     * @param device   대상 장비
     * @param incident 복구된 장애 정보
     * @return 발송할 메시지 문자열
     */
    private String buildRecoveryMessage(Device device, Incident incident) {
        // 지속 시간(초)을 분/초 단위로 변환하여 메시지에 표시
        // 예: 185초 → 3분 5초 (몫 = 분, 나머지 = 초)
        long minutes = incident.getDurationSeconds() / 60;
        long seconds = incident.getDurationSeconds() % 60;

        return "[NetWatch] 장애 복구\n" +
               "장비명: " + device.getDeviceName() + "\n" +
               "IP: " + device.getIpAddress() + "\n" +
               "복구시각: " + incident.getRecoveredAt().format(FORMATTER) + "\n" +
               "지속시간: " + minutes + "분 " + seconds + "초";
    }

    /**
     * 전체 알림 목록을 조회한다.
     *
     * @return 알림 목록
     */
    public List<Notification> findAll() {
        return notificationMapper.findAll();
    }

    /**
     * 특정 장비의 알림 목록을 조회한다.
     *
     * @param deviceId 장비 ID
     * @return 알림 목록
     */
    public List<Notification> findByDeviceId(Long deviceId) {
        return notificationMapper.findByDeviceId(deviceId);
    }
}
