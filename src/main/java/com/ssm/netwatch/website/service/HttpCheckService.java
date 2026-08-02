package com.ssm.netwatch.website.service;

import com.ssm.netwatch.diagnosis.service.DiagnosisService;
import com.ssm.netwatch.incident.service.WebsiteIncidentService;
import com.ssm.netwatch.website.domain.HttpCheckLog;
import com.ssm.netwatch.website.domain.Website;
import com.ssm.netwatch.website.mapper.HttpCheckLogMapper;
import com.ssm.netwatch.website.mapper.WebsiteMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import javax.net.ssl.SSLException;
import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 등록된 웹사이트를 주기적으로 HTTP GET 점검하고 상태를 갱신하는 서비스. (WEB-07~13)
 *
 * <p>PingService와 같은 흐름:
 * 스케줄러 호출 → 검사 주기가 도래한 활성 웹사이트 선별 → HTTP GET 실행
 * → 로그 저장(HTTP_CHECK_LOGS) → 상태 갱신(WEBSITES) → DOWN 확정/복구 시 통보.
 *
 * <p>[학습 포인트 - 사이트별 검사 주기]
 * Ping과 달리 웹사이트는 대상마다 검사 주기(check_interval_seconds)가 다르다.
 * 스케줄러 자체는 짧은 고정 주기(기본 10초)로 돌고, 사이트별 마지막 검사
 * 시각과 주기를 비교해 "검사 시점이 도래한" 사이트만 실제로 검사한다.
 * 마지막 검사 시각은 메모리(Map)에만 보관하므로 재시작하면 초기화되어
 * 첫 주기에 전체 사이트를 한 번 검사한다 — 모니터링 특성상 문제 없는 동작.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class HttpCheckService {

    /** DOWN 확정 기준: 연속 실패 횟수 (WEB-12) */
    private static final int DOWN_THRESHOLD = 3;

    /** DOWN 상태에서의 복구 기준: 연속 성공 횟수 (WEB-13) */
    private static final int RECOVERY_THRESHOLD = 2;

    private final WebsiteMapper websiteMapper;
    private final HttpCheckLogMapper httpCheckLogMapper;
    private final WebsiteIncidentService websiteIncidentService;
    private final DiagnosisService diagnosisService;

    /** 사이트별 마지막 검사 시각. ConcurrentHashMap은 동시 접근에 안전한 Map 구현체. */
    private final Map<Long, LocalDateTime> lastCheckedMap = new ConcurrentHashMap<>();

    /**
     * 모든 검사가 공유하는 HTTP 클라이언트.
     *
     * <p>[학습 포인트 - java.net.http.HttpClient (Java 11+)]
     * - HttpClient는 불변·스레드 세이프라서 하나를 만들어 재사용하는 것이 권장된다.
     * - followRedirects(NORMAL): 3xx 응답 시 리다이렉트를 자동으로 따라간다
     *   (단, HTTPS→HTTP 다운그레이드는 보안상 따라가지 않음).
     * - connectTimeout은 "TCP 연결 수립"까지의 한도이고, 요청별 timeout(아래
     *   HttpRequest에 설정)은 응답 수신까지 전체 한도라 별개다.
     */
    private final HttpClient httpClient = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    /**
     * 활성화된 웹사이트 중 검사 주기가 도래한 대상에 HTTP GET 점검을 수행한다.
     *
     * <p>fixedDelayString이므로 이전 실행이 끝난 뒤 지정 시간 후 재실행 —
     * 사이트가 많아 검사가 오래 걸려도 실행이 겹치지 않는다.
     */
    @Scheduled(fixedDelayString = "${netwatch.monitoring.http-check-interval-ms:10000}")
    public void checkAllWebsites() {
        List<Website> websites = websiteMapper.findAllEnabled();
        LocalDateTime now = LocalDateTime.now();
        for (Website website : websites) {
            if (isDue(website, now)) {
                checkWebsite(website);
                lastCheckedMap.put(website.getWebsiteId(), now);
            }
        }
    }

    /**
     * 해당 웹사이트의 검사 시점이 도래했는지 판단한다.
     *
     * @param website 대상 웹사이트
     * @param now     현재 시각
     * @return 마지막 검사 이력이 없거나, 마지막 검사 + 주기가 현재 시각 이전이면 true
     */
    private boolean isDue(Website website, LocalDateTime now) {
        LocalDateTime last = lastCheckedMap.get(website.getWebsiteId());
        return last == null || !now.isBefore(last.plusSeconds(website.getCheckIntervalSeconds()));
    }

    /**
     * 단일 웹사이트에 대해 HTTP GET을 실행하고 결과를 저장한 뒤 상태를 갱신한다.
     *
     * <p>성공 판정 기준(WEB-08): 상태 코드 400 미만이면 성공.
     * 2xx는 정상, 3xx는 리다이렉트 자동 추적 후의 결과이므로 통과시키고,
     * 4xx/5xx는 HTTP_ERROR로 실패 처리한다. 연결 자체가 실패한 경우
     * (타임아웃, DNS 실패 등)는 상태 코드 없이(null) 실패 처리한다.
     *
     * @param website 점검할 웹사이트
     */
    private void checkWebsite(Website website) {
        long startTime = System.currentTimeMillis();
        boolean isSuccess = false;
        Integer statusCode = null;
        Integer responseTimeMs = null;
        String errorType = null;
        String errorMessage = null;

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(website.getUrl()))
                    .timeout(Duration.ofMillis(website.getTimeoutMs()))
                    .GET()
                    .build();

            // BodyHandlers.discarding(): 응답 본문을 읽지 않고 버린다.
            // 접속 가능 여부와 상태 코드만 확인하면 되므로 본문 다운로드를 생략해
            // 검사 부하와 응답 시간 왜곡(대용량 페이지)을 줄인다 (WEB-09)
            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            responseTimeMs = (int) (System.currentTimeMillis() - startTime);
            statusCode = response.statusCode();

            if (statusCode < 400) {
                isSuccess = true;
            } else {
                errorType = "HTTP_ERROR";
                errorMessage = "HTTP 상태 코드 " + statusCode;
            }
        } catch (InterruptedException e) {
            // 인터럽트는 "스레드 중단 요청" 신호이므로 플래그를 복원해 상위에 전파한다
            Thread.currentThread().interrupt();
            errorType = "INTERRUPTED";
            errorMessage = e.getMessage();
        } catch (Exception e) {
            errorType = classifyError(e);
            errorMessage = e.getMessage();
            log.warn("HTTP 검사 실패 - 웹사이트: {} ({}), 유형: {}, 오류: {}",
                    website.getWebsiteName(), website.getUrl(), errorType, e.getMessage());
        }

        // 결과 저장과 상태 갱신은 성공/실패 관계없이 항상 수행 (WEB-10)
        saveHttpCheckLog(website.getWebsiteId(), isSuccess, statusCode, responseTimeMs, errorType, errorMessage);
        updateWebsiteStatus(website, isSuccess);
    }

    /**
     * HTTP 검사 결과에 따라 웹사이트의 실패/성공 횟수와 상태를 갱신하고,
     * DOWN 확정/복구 시 장애 처리를 위임한다. (WEB-11~13)
     *
     * <p>상태 전이 규칙 — Ping(1회 실패 즉시 DOWN)과 달리 웹사이트는
     * 일시적 오류 오탐을 줄이기 위해 단계적으로 전이한다:
     * <ul>
     *   <li>실패 1~2회 연속: WARNING (잠정 경고 — 알림·장애 처리 없음)</li>
     *   <li>실패 3회 연속: DOWN 확정 → 장애 생성·알림·종합 진단</li>
     *   <li>WARNING/UNKNOWN에서 성공: 즉시 UP 복구, 실패 횟수 초기화</li>
     *   <li>DOWN에서 성공: 2회 연속 성공해야 UP 복구 → 장애 종료</li>
     * </ul>
     *
     * @param website   대상 웹사이트
     * @param isSuccess 이번 검사의 성공 여부
     */
    private void updateWebsiteStatus(Website website, boolean isSuccess) {
        String prevStatus = website.getStatus();
        int failCount;
        int successCount;
        String newStatus;

        if (isSuccess) {
            failCount = 0;
            successCount = website.getSuccessCount() + 1;
            if ("DOWN".equals(prevStatus)) {
                // DOWN 상태에서는 일시적 성공 1회로 복구를 확정하지 않는다 (WEB-13)
                newStatus = (successCount >= RECOVERY_THRESHOLD) ? "UP" : "DOWN";
            } else {
                // UNKNOWN(첫 검사), UP(유지), WARNING(잠정 경고 해제)은 즉시 UP
                newStatus = "UP";
            }
        } else {
            failCount = website.getFailCount() + 1;
            successCount = 0;
            if ("DOWN".equals(prevStatus)) {
                newStatus = "DOWN";
            } else {
                // 1~2회는 잠정 경고(WARNING), 3회 도달 시 DOWN 확정 (WEB-11, WEB-12)
                newStatus = (failCount >= DOWN_THRESHOLD) ? "DOWN" : "WARNING";
            }
        }

        websiteMapper.updateHttpResult(website.getWebsiteId(), failCount, successCount, newStatus);

        // 상태 변경 시 장애 발생/복구 처리 — DOWN 확정과 DOWN→UP 복구만 이벤트로 다룬다
        // (UNKNOWN→UP, WARNING→UP, UP↔WARNING 전환은 장애가 아니므로 통보하지 않음)
        if (!prevStatus.equals(newStatus)) {
            log.info("웹사이트 상태 변경 - {}: {} → {}", website.getWebsiteName(), prevStatus, newStatus);
            if ("DOWN".equals(newStatus)) {
                websiteIncidentService.handleWebsiteDown(website);
            } else if ("DOWN".equals(prevStatus) && "UP".equals(newStatus)) {
                websiteIncidentService.handleWebsiteRecovered(website);
            }
        }

        // 종합 진단 평가 (DIAG-01) — 장애 처리 후에 실행해야 DOWN 확정 진단이
        // 방금 생성된 OPEN 장애와 연결된다. WARNING 등 잠정 상태 제외와
        // "코드 변경 시에만 저장"은 diagnose() 내부에서 처리한다
        website.setStatus(newStatus);
        diagnosisService.diagnose(website);
    }

    /**
     * 예외를 오류 유형 문자열로 분류한다.
     *
     * <p>[학습 포인트 - 원인 체인(cause chain) 순회]
     * HttpClient의 예외는 실제 원인(UnknownHostException 등)이 IOException에
     * 감싸여 던져지는 경우가 있어, getCause()를 따라가며 검사해야 정확히 분류된다.
     *
     * @param e 발생한 예외
     * @return TIMEOUT, CONNECT_FAIL, DNS_FAIL, SSL_ERROR, INVALID_URL, UNKNOWN 중 하나
     */
    private String classifyError(Exception e) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (t instanceof HttpTimeoutException) {
                return "TIMEOUT";
            }
            if (t instanceof UnknownHostException) {
                return "DNS_FAIL";
            }
            if (t instanceof SSLException) {
                return "SSL_ERROR";
            }
            if (t instanceof ConnectException) {
                return "CONNECT_FAIL";
            }
            if (t instanceof IllegalArgumentException) {
                return "INVALID_URL";
            }
        }
        return "UNKNOWN";
    }

    /**
     * HTTP 검사 결과를 로그로 저장한다. (WEB-10)
     *
     * <p>성공이든 실패든 매 검사마다 1건씩 저장한다(append-only 이력).
     *
     * @param websiteId      웹사이트 ID
     * @param isSuccess      검사 성공 여부
     * @param statusCode     HTTP 상태 코드 (연결 실패 시 null)
     * @param responseTimeMs 응답 시간(ms)
     * @param errorType      실패 시 오류 유형
     * @param errorMessage   실패 시 오류 메시지
     */
    private void saveHttpCheckLog(Long websiteId, boolean isSuccess, Integer statusCode,
                                  Integer responseTimeMs, String errorType, String errorMessage) {
        HttpCheckLog httpCheckLog = HttpCheckLog.builder()
                .websiteId(websiteId)
                .success(isSuccess)
                .statusCode(statusCode)
                .responseTimeMs(responseTimeMs)
                .errorType(errorType)
                .errorMessage(errorMessage)
                .checkedAt(LocalDateTime.now())
                .build();
        httpCheckLogMapper.insert(httpCheckLog);
    }
}
