package com.ssm.netwatch.notification.service;

import com.ssm.netwatch.diagnosis.domain.Diagnosis;
import com.ssm.netwatch.incident.domain.WebsiteIncident;
import com.ssm.netwatch.notification.domain.WebsiteNotification;
import com.ssm.netwatch.notification.mapper.WebsiteNotificationMapper;
import com.ssm.netwatch.website.domain.Website;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 웹사이트 개별 알림과 종합 진단 알림을 생성하고 발송하는 서비스. (NOTI-04~08)
 *
 * <p>NotificationService와 같은 역할 분담 — 메시지 구성/재시도/이력 저장은
 * 여기서 담당하고, 실제 카카오 API 호출은 KakaoTalkClient에 위임한다.
 * 기존 장비 알림 코드는 변경하지 않고 웹사이트용을 별도로 둔다.
 *
 * <p>중복 방지(NOTI-06)는 호출 측에서 보장된다:
 * DOWN/RECOVERY는 상태 전환 시에만, 진단 알림은 진단 코드 변경 시에만 호출된다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebsiteNotificationService {

    /** 발송 실패 시 최대 시도 횟수(첫 시도 포함 2회). 초과 시 FAIL로 확정한다. */
    private static final int MAX_RETRY = 2;

    /** 메시지에 표시할 시각 포맷 (예: 2026-08-02 14:30:00) */
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final WebsiteNotificationMapper websiteNotificationMapper;
    private final KakaoTalkClient kakaoTalkClient;

    /**
     * 웹사이트 장애 발생(DOWN) 알림을 발송한다. (NOTI-04)
     *
     * <p>WebsiteIncidentService.handleWebsiteDown()에서 장애 기록 직후 호출된다.
     *
     * @param website  대상 웹사이트
     * @param incident 발생한 장애 정보
     */
    public void sendDownAlert(Website website, WebsiteIncident incident) {
        String message = "[NetWatch] 웹사이트 장애 발생\n" +
                "웹사이트: " + website.getWebsiteName() + "\n" +
                "URL: " + website.getUrl() + "\n" +
                "사유: " + incident.getReason() + "\n" +
                "발생시각: " + incident.getStartedAt().format(FORMATTER);
        send(website.getWebsiteId(), incident.getWebsiteIncidentId(), null, "DOWN", message);
    }

    /**
     * 웹사이트 장애 복구(RECOVERY) 알림을 발송한다. (NOTI-08)
     *
     * <p>WebsiteIncidentService.handleWebsiteRecovered()에서 장애 종료 직후 호출된다.
     *
     * @param website  대상 웹사이트
     * @param incident 복구된 장애 정보
     */
    public void sendRecoveryAlert(Website website, WebsiteIncident incident) {
        long minutes = incident.getDurationSeconds() / 60;
        long seconds = incident.getDurationSeconds() % 60;
        String message = "[NetWatch] 웹사이트 장애 복구\n" +
                "웹사이트: " + website.getWebsiteName() + "\n" +
                "URL: " + website.getUrl() + "\n" +
                "복구시각: " + incident.getRecoveredAt().format(FORMATTER) + "\n" +
                "지속시간: " + minutes + "분 " + seconds + "초";
        send(website.getWebsiteId(), incident.getWebsiteIncidentId(), null, "RECOVERY", message);
    }

    /**
     * 종합 진단(DIAGNOSIS) 알림을 발송한다. (NOTI-05)
     *
     * <p>새 장애 진단과 종합 정상화(ALL_NORMAL 복귀) 모두 이 유형으로 발송한다.
     * 추정 원인, 관련 대상 상태, 권장 확인 항목을 포함한다.
     *
     * @param website   대상 웹사이트
     * @param diagnosis 종합 진단 결과
     */
    public void sendDiagnosisAlert(Website website, Diagnosis diagnosis) {
        String message = "[NetWatch] 종합 장애 진단\n" +
                "웹사이트: " + website.getWebsiteName() + "\n" +
                "진단: " + diagnosis.getProbableCause() + " (" + diagnosis.getDiagnosisCode() + ")\n" +
                buildStatusLine(diagnosis) + "\n" +
                "권장 조치: " + diagnosis.getRecommendedAction() + "\n" +
                "진단시각: " + diagnosis.getDiagnosedAt().format(FORMATTER);
        send(website.getWebsiteId(), diagnosis.getWebsiteIncidentId(), diagnosis.getDiagnosisId(),
                "DIAGNOSIS", message);
    }

    /**
     * 진단 변경(DIAGNOSIS_CHANGE) 알림을 발송한다. (NOTI-07)
     *
     * <p>장애 진행 중 진단 코드가 다른 장애 코드로 바뀐 경우,
     * 변경 전후 진단을 함께 담아 발송한다.
     *
     * @param website       대상 웹사이트
     * @param prevDiagnosis 변경 전 진단
     * @param newDiagnosis  변경 후 진단
     */
    public void sendDiagnosisChangeAlert(Website website, Diagnosis prevDiagnosis, Diagnosis newDiagnosis) {
        String message = "[NetWatch] 종합 진단 변경\n" +
                "웹사이트: " + website.getWebsiteName() + "\n" +
                "변경 전: " + prevDiagnosis.getProbableCause() + " (" + prevDiagnosis.getDiagnosisCode() + ")\n" +
                "변경 후: " + newDiagnosis.getProbableCause() + " (" + newDiagnosis.getDiagnosisCode() + ")\n" +
                buildStatusLine(newDiagnosis) + "\n" +
                "권장 조치: " + newDiagnosis.getRecommendedAction() + "\n" +
                "진단시각: " + newDiagnosis.getDiagnosedAt().format(FORMATTER);
        send(website.getWebsiteId(), newDiagnosis.getWebsiteIncidentId(), newDiagnosis.getDiagnosisId(),
                "DIAGNOSIS_CHANGE", message);
    }

    /**
     * 진단 시점의 대상별 상태를 한 줄로 구성한다.
     *
     * @param diagnosis 진단 결과
     * @return 상태 표시 줄 (예: 상태: 웹 DOWN / 서버 UP / 네트워크 UP)
     */
    private String buildStatusLine(Diagnosis diagnosis) {
        return "상태: 웹 " + diagnosis.getWebsiteStatus() +
                " / 서버 " + diagnosis.getServerStatus() +
                " / 네트워크 " + diagnosis.getNetworkStatus();
    }

    /**
     * 카카오톡 메시지를 전송하고, 실패 시 최대 재시도 횟수만큼 재시도한 뒤
     * 최종 발송 결과를 알림 이력으로 저장한다.
     *
     * <p>NotificationService.send()와 같은 정책 — 4개 공개 메서드의
     * 공통 발송 로직을 private 메서드로 모았다.
     *
     * @param websiteId         대상 웹사이트 ID
     * @param websiteIncidentId 관련 장애 ID (없으면 null)
     * @param diagnosisId       관련 진단 ID (진단 알림인 경우)
     * @param type              알림 유형 (DOWN, RECOVERY, DIAGNOSIS, DIAGNOSIS_CHANGE)
     * @param message           전송할 메시지 내용
     */
    private void send(Long websiteId, Long websiteIncidentId, Long diagnosisId,
                      String type, String message) {
        boolean success = false;
        String errorMessage = null;

        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            success = kakaoTalkClient.send(message);
            if (success) {
                break;
            }
            log.warn("카카오톡 전송 실패 ({}/{}회) - type: {}, websiteId: {}", attempt, MAX_RETRY, type, websiteId);
        }

        if (!success) {
            errorMessage = "최대 재시도 횟수(" + MAX_RETRY + "회) 초과";
            log.error("카카오톡 전송 최종 실패 - type: {}, websiteId: {}", type, websiteId);
        }

        WebsiteNotification notification = WebsiteNotification.builder()
                .websiteId(websiteId)
                .websiteIncidentId(websiteIncidentId)
                .diagnosisId(diagnosisId)
                .notificationType(type)
                .message(message)
                .sendStatus(success ? "SUCCESS" : "FAIL")
                .sentAt(success ? LocalDateTime.now() : null)
                .errorMessage(errorMessage)
                .build();

        websiteNotificationMapper.insert(notification);
    }

    /**
     * 전체 웹사이트 알림 목록을 조회한다.
     *
     * @return 알림 목록
     */
    public List<WebsiteNotification> findAll() {
        return websiteNotificationMapper.findAll();
    }
}
