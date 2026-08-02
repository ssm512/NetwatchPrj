package com.ssm.netwatch.incident.service;

import com.ssm.netwatch.incident.domain.WebsiteIncident;
import com.ssm.netwatch.incident.mapper.WebsiteIncidentMapper;
import com.ssm.netwatch.notification.service.WebsiteNotificationService;
import com.ssm.netwatch.website.domain.Website;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * 웹사이트 장애 발생/복구 처리 및 조회를 담당하는 서비스. (INC-04)
 *
 * <p>IncidentService와 같은 협력 구조:
 * website(HttpCheckService)가 DOWN 확정/복구를 감지해서 이 서비스를 호출하면,
 * 여기서 장애를 기록(WEBSITE_INCIDENTS)하고 알림과 종합 진단을 위임한다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WebsiteIncidentService {

    private final WebsiteIncidentMapper websiteIncidentMapper;
    private final WebsiteNotificationService websiteNotificationService;

    /**
     * 웹사이트 DOWN 확정 시 호출 — OPEN 상태 장애가 없을 때만 신규 생성하고,
     * 개별 장애 알림 발송과 종합 진단 실행을 위임한다.
     *
     * <p>IncidentService.handleDeviceDown()과 같은 멱등성 방어 로직 —
     * 이미 OPEN 장애가 있으면 그대로 반환해 중복 생성/중복 알림을 막는다.
     *
     * @param website DOWN으로 확정된 웹사이트
     * @return 신규 생성된 장애, 이미 OPEN 상태 장애가 있으면 기존 장애
     */
    public WebsiteIncident handleWebsiteDown(Website website) {
        WebsiteIncident existing = websiteIncidentMapper.findOpenByWebsiteId(website.getWebsiteId());
        if (existing != null) {
            return existing;  // 이미 OPEN 장애 존재 — 중복 생성/중복 알림 방지
        }

        WebsiteIncident incident = WebsiteIncident.builder()
                .websiteId(website.getWebsiteId())
                .incidentStatus("OPEN")
                .startedAt(LocalDateTime.now())
                .reason("HTTP 3회 연속 실패")
                .build();

        websiteIncidentMapper.insert(incident);
        log.info("웹사이트 장애 생성 - {} (websiteIncidentId: {})",
                website.getWebsiteName(), incident.getWebsiteIncidentId());

        // 기록을 마친 뒤 개별 장애 알림 발송을 위임 (NOTI-04)
        // 종합 진단은 HttpCheckService가 매 검사 후 실행하므로 여기서 호출하지 않는다
        websiteNotificationService.sendDownAlert(website, incident);
        return incident;
    }

    /**
     * 웹사이트 복구 감지 시 호출 — OPEN 장애를 CLOSED로 처리하고
     * 복구 알림 발송을 위임한다.
     *
     * @param website 복구된 웹사이트
     */
    public void handleWebsiteRecovered(Website website) {
        WebsiteIncident incident = websiteIncidentMapper.findOpenByWebsiteId(website.getWebsiteId());
        if (incident == null) {
            // 처리할 OPEN 장애 없음 — 조용히 무시한다
            return;
        }

        LocalDateTime recoveredAt = LocalDateTime.now();
        long durationSeconds = ChronoUnit.SECONDS.between(incident.getStartedAt(), recoveredAt);

        incident.setIncidentStatus("CLOSED");
        incident.setRecoveredAt(recoveredAt);
        incident.setDurationSeconds(durationSeconds);

        websiteIncidentMapper.close(incident);
        log.info("웹사이트 장애 복구 - {} (websiteIncidentId: {}, 지속: {}초)",
                website.getWebsiteName(), incident.getWebsiteIncidentId(), durationSeconds);

        // 개별 복구 알림 발송 (NOTI-08) — 종합 정상화 진단 알림은 같은 검사 흐름의
        // 직후 진단에서 DiagnosisService가 ALL_NORMAL 변경을 감지해 발송한다
        websiteNotificationService.sendRecoveryAlert(website, incident);
    }

    /**
     * 특정 웹사이트의 OPEN 상태 장애를 조회한다.
     *
     * <p>DiagnosisService가 진단 이력에 관련 장애를 연결할 때 사용한다.
     *
     * @param websiteId 웹사이트 ID
     * @return OPEN 장애, 없으면 null
     */
    public WebsiteIncident findOpenByWebsiteId(Long websiteId) {
        return websiteIncidentMapper.findOpenByWebsiteId(websiteId);
    }

    /**
     * 전체 웹사이트 장애 목록을 조회한다.
     *
     * @return 장애 목록
     */
    public List<WebsiteIncident> findAll() {
        return websiteIncidentMapper.findAll();
    }
}
