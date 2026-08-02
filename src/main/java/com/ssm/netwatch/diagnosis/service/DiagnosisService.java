package com.ssm.netwatch.diagnosis.service;

import com.ssm.netwatch.diagnosis.domain.Diagnosis;
import com.ssm.netwatch.diagnosis.mapper.DiagnosisMapper;
import com.ssm.netwatch.incident.domain.WebsiteIncident;
import com.ssm.netwatch.incident.service.WebsiteIncidentService;
import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.monitoring.domain.PingLog;
import com.ssm.netwatch.monitoring.mapper.DeviceMapper;
import com.ssm.netwatch.monitoring.mapper.PingLogMapper;
import com.ssm.netwatch.notification.service.WebsiteNotificationService;
import com.ssm.netwatch.website.domain.Website;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 의존 관계(웹사이트→서버→상위 장비)의 최근 상태를 조합해 종합 장애 원인을
 * 추정하는 서비스. (DIAG-01~08)
 *
 * <p>규칙 기반 진단: 세 대상의 상태 조합을 판단 기준표(시나리오 7.4)에 대응시켜
 * 진단 코드/추정 원인/권장 조치를 결정하고 이력으로 저장한다.
 *
 * <p>[설계 결정 - 진단 실행 시점]
 * 매 HTTP 검사 후 평가하되, 직전 진단과 코드가 같으면 저장하지 않는다.
 * DOWN 확정 시에만 진단하면 "웹사이트는 UP인데 Ping만 DOWN"인
 * PING_BLOCKED_SUSPECTED(DIAG-08)를 영영 감지할 수 없기 때문이다.
 * 코드 변경 시에만 저장하므로 이력 폭증이 없고, 이 "변경 감지"가
 * 그대로 진단 알림 중복 방지(NOTI-06)와 변경 알림(NOTI-07)의 기준이 된다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DiagnosisService {

    /**
     * Ping 결과 유효 시간(초). 마지막 Ping 검사가 이 시간보다 오래됐으면
     * 판단 근거로 쓰지 않고 UNKNOWN 처리한다. (DIAG-02)
     * Ping 주기(기본 30초)의 4배 — 일시적 지연을 허용하면서 낡은 상태는 배제.
     */
    private static final long PING_VALIDITY_SECONDS = 120;

    private final DiagnosisMapper diagnosisMapper;
    private final DeviceMapper deviceMapper;
    private final PingLogMapper pingLogMapper;
    private final WebsiteIncidentService websiteIncidentService;
    private final WebsiteNotificationService websiteNotificationService;

    /**
     * 웹사이트에 대한 종합 장애 진단을 수행하고, 직전 진단과 코드가
     * 달라진 경우에만 이력으로 저장한다.
     *
     * <p>website.status가 WARNING/UNKNOWN이면 잠정 단계이므로 진단하지 않는다
     * (시나리오 7.2: 1~2회 실패 단계에서는 종합 장애 판단을 수행하지 않음).
     *
     * @param website 진단 대상 웹사이트 (status는 이번 검사 반영 후의 값)
     * @return 새로 저장된 진단, 진단 대상이 아니거나 직전과 동일하면 null
     */
    public Diagnosis diagnose(Website website) {
        String websiteStatus = website.getStatus();
        if (!"UP".equals(websiteStatus) && !"DOWN".equals(websiteStatus)) {
            return null;  // WARNING/UNKNOWN — 확정 상태가 아니므로 진단 제외
        }

        // 1. 의존 관계를 따라 서버와 상위 네트워크 장비의 최근 Ping 상태 수집 (DIAG-01)
        Device server = (website.getServerDeviceId() != null)
                ? deviceMapper.findById(website.getServerDeviceId()) : null;
        Device network = (server != null && server.getParentDeviceId() != null)
                ? deviceMapper.findById(server.getParentDeviceId()) : null;
        String serverStatus = resolvePingStatus(server);
        String networkStatus = resolvePingStatus(network);

        // 2. 상태 조합을 판단 기준표에 대응시켜 진단 결정
        Diagnosis diagnosis = applyRules(websiteStatus, serverStatus, networkStatus);

        // 3. 직전 진단과 코드가 같으면 저장 생략 (변경 감지)
        Diagnosis latest = diagnosisMapper.findLatestByWebsiteId(website.getWebsiteId());
        if (latest != null && latest.getDiagnosisCode().equals(diagnosis.getDiagnosisCode())) {
            return null;
        }

        // 4. 진단 이력 저장 (DIAG-07) — 관련 OPEN 장애가 있으면 연결
        WebsiteIncident openIncident = websiteIncidentService.findOpenByWebsiteId(website.getWebsiteId());
        diagnosis.setWebsiteId(website.getWebsiteId());
        diagnosis.setWebsiteIncidentId(openIncident != null ? openIncident.getWebsiteIncidentId() : null);
        diagnosis.setDiagnosedAt(LocalDateTime.now());
        diagnosisMapper.insert(diagnosis);

        log.info("종합 진단 - {}: {} (웹: {}, 서버: {}, 네트워크: {})",
                website.getWebsiteName(), diagnosis.getDiagnosisCode(),
                websiteStatus, serverStatus, networkStatus);

        // 5. 진단 알림 발송 (NOTI-05, NOTI-07)
        sendDiagnosisNotification(website, latest, diagnosis);
        return diagnosis;
    }

    /**
     * 진단 변경 내용에 따라 알림 유형을 결정해 발송을 위임한다.
     *
     * <p>발송 규칙 (NOTI-05~07):
     * <ul>
     *   <li>첫 장애 진단 (이전이 없거나 정상): DIAGNOSIS 알림</li>
     *   <li>장애 진단 → 다른 장애 진단: DIAGNOSIS_CHANGE 알림 (변경 전후 포함)</li>
     *   <li>장애 진단 → ALL_NORMAL: 종합 정상화 DIAGNOSIS 알림</li>
     *   <li>최초 정상(이전 진단 없이 ALL_NORMAL): 알림 없음 — 장애가 아니므로</li>
     * </ul>
     *
     * @param website 대상 웹사이트
     * @param prev    직전 진단 (없으면 null)
     * @param current 이번에 저장된 진단
     */
    private void sendDiagnosisNotification(Website website, Diagnosis prev, Diagnosis current) {
        boolean currentNormal = "ALL_NORMAL".equals(current.getDiagnosisCode());
        boolean prevFailure = prev != null && !"ALL_NORMAL".equals(prev.getDiagnosisCode());

        if (currentNormal) {
            if (prevFailure) {
                websiteNotificationService.sendDiagnosisAlert(website, current);  // 종합 정상화
            }
        } else if (prevFailure) {
            websiteNotificationService.sendDiagnosisChangeAlert(website, prev, current);
        } else {
            websiteNotificationService.sendDiagnosisAlert(website, current);  // 첫 장애 진단
        }
    }

    /**
     * 장비의 최근 Ping 상태를 판단 근거로 쓸 수 있는지 확인하고 상태를 반환한다. (DIAG-02)
     *
     * <p>UNKNOWN을 반환하는 경우: 장비 미연결, Ping 이력 없음,
     * 마지막 검사 시각이 유효 시간(120초)을 초과한 경우.
     *
     * @param device 확인할 장비 (미연결 시 null)
     * @return UP, DOWN, UNKNOWN 중 하나
     */
    private String resolvePingStatus(Device device) {
        if (device == null) {
            return "UNKNOWN";
        }
        List<PingLog> recentLogs = pingLogMapper.findRecentByDeviceId(device.getDeviceId(), 1);
        if (recentLogs.isEmpty()) {
            return "UNKNOWN";
        }
        LocalDateTime lastCheckedAt = recentLogs.get(0).getCheckedAt();
        if (lastCheckedAt.isBefore(LocalDateTime.now().minusSeconds(PING_VALIDITY_SECONDS))) {
            return "UNKNOWN";  // 낡은 결과 — 판단 근거에서 제외
        }
        return device.getStatus();
    }

    /**
     * 상태 조합을 판단 기준표(시나리오 7.4)에 대응시켜 진단을 결정한다.
     *
     * <p>UNKNOWN이 포함된 조합은 기준표에 없으므로 "판단 근거 부족"으로 보고
     * STATUS_CONFLICT로 진단한다 — 의존 관계 미설정이나 Ping 검사 누락을
     * 관리자가 확인하도록 유도한다.
     *
     * @param websiteStatus 웹사이트 상태 (UP/DOWN)
     * @param serverStatus  서버 상태 (UP/DOWN/UNKNOWN)
     * @param networkStatus 상위 네트워크 장비 상태 (UP/DOWN/UNKNOWN)
     * @return 코드/종합 상태/추정 원인/권장 조치가 채워진 진단 (아직 저장 전)
     */
    private Diagnosis applyRules(String websiteStatus, String serverStatus, String networkStatus) {
        String code;
        String overall;
        String cause;
        String action;

        boolean serverDown = "DOWN".equals(serverStatus);
        boolean networkDown = "DOWN".equals(networkStatus);
        boolean hasUnknown = "UNKNOWN".equals(serverStatus) || "UNKNOWN".equals(networkStatus);

        if ("DOWN".equals(websiteStatus)) {
            if (hasUnknown) {
                code = "STATUS_CONFLICT";
                overall = "DOWN";
                cause = "판단 근거 부족: 서버 또는 상위 장비 상태를 확인할 수 없음";
                action = "웹사이트의 서버 연결, 서버의 상위 장비 연결 및 Ping 검사 동작 여부 확인";
            } else if (networkDown && serverDown) {
                code = "NETWORK_FAILURE_SUSPECTED";
                overall = "DOWN";
                cause = "네트워크 연결 장애 가능성";
                action = "상위 네트워크 장비 및 연결 구간 확인";
            } else if (!networkDown && serverDown) {
                code = "SERVER_FAILURE_SUSPECTED";
                overall = "DOWN";
                cause = "서버 장애 가능성";
                action = "서버 전원, OS 및 네트워크 인터페이스 확인";
            } else if (networkDown) {
                code = "STATUS_CONFLICT";
                overall = "DOWN";
                cause = "상태 불일치: 상위 장비는 DOWN이나 서버는 UP";
                action = "네트워크 경로, ICMP 정책 또는 모니터링 관계 확인";
            } else {
                code = "WEB_SERVICE_FAILURE_SUSPECTED";
                overall = "DOWN";
                cause = "웹 서비스 또는 애플리케이션 장애 가능성";
                action = "웹 서버, 프로세스 및 서비스 포트 확인";
            }
        } else {
            // 웹사이트 UP — Ping 한쪽만 DOWN이면 ICMP 차단 추정 (DIAG-08)
            if (serverDown ^ networkDown) {
                code = "PING_BLOCKED_SUSPECTED";
                overall = "DEGRADED";
                cause = "서버 또는 상위 장비 Ping 차단 혹은 검사 오류 가능성";
                action = "ICMP 차단 정책 또는 검사 시각 차이 확인";
            } else if (serverDown) {
                // 서버·상위 장비 모두 DOWN인데 웹은 UP — 기준표에 없는 불일치
                code = "STATUS_CONFLICT";
                overall = "DEGRADED";
                cause = "상태 불일치: Ping은 모두 DOWN이나 웹사이트는 정상 응답";
                action = "ICMP 정책, 네트워크 경로 및 모니터링 관계 확인";
            } else {
                code = "ALL_NORMAL";
                overall = "UP";
                cause = "전체 서비스 정상";
                action = "조치 불필요";
            }
        }

        return Diagnosis.builder()
                .overallStatus(overall)
                .diagnosisCode(code)
                .websiteStatus(websiteStatus)
                .serverStatus(serverStatus)
                .networkStatus(networkStatus)
                .probableCause(cause)
                .recommendedAction(action)
                .build();
    }

    /**
     * 특정 웹사이트의 가장 최근 진단을 조회한다.
     *
     * @param websiteId 웹사이트 ID
     * @return 최근 진단, 없으면 null
     */
    public Diagnosis findLatestByWebsiteId(Long websiteId) {
        return diagnosisMapper.findLatestByWebsiteId(websiteId);
    }

    /**
     * 전체 진단 이력을 조회한다.
     *
     * @return 진단 이력 목록
     */
    public List<Diagnosis> findAll() {
        return diagnosisMapper.findAll();
    }

    /**
     * 기간, 진단 코드 및 대상 웹사이트로 진단 이력을 조회한다. (INC-05)
     *
     * @param websiteId     대상 웹사이트 ID (null이면 전체)
     * @param diagnosisCode 진단 코드 (null이면 전체)
     * @param from          진단 시각 시작 (null이면 제한 없음)
     * @param to            진단 시각 끝 (null이면 제한 없음)
     * @return 조건에 맞는 진단 이력 목록
     */
    public List<Diagnosis> findByFilter(Long websiteId, String diagnosisCode,
                                        LocalDateTime from, LocalDateTime to) {
        return diagnosisMapper.findByFilter(websiteId, diagnosisCode, from, to);
    }
}
