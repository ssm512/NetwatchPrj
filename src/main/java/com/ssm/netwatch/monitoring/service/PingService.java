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

/**
 * 등록된 장비를 주기적으로 Ping 점검하고 상태를 갱신하는 서비스.
 *
 * <p>NetWatch Phase 1의 핵심 모니터링 엔진. 전체 흐름:
 * 스케줄러가 pingAllDevices() 호출 → 활성 장비 목록 조회 → 장비별 Ping 실행
 * → 결과 로그 저장(PING_LOGS) → 상태 갱신(DEVICES)
 * → 상태가 바뀌면(UP↔DOWN) IncidentService에 장애 발생/복구 통보.
 *
 * <p>[학습 포인트]
 * - {@code @Slf4j}: Lombok이 log 변수를 자동 생성 — 로깅 코드 간소화.
 * - 다른 feature 패키지(incident)의 서비스를 주입받는 구조:
 *   monitoring은 "감지"까지만 하고 장애 판단/기록은 incident가 담당한다.
 *   같은 이유로 알림(notification)도 incident를 거쳐 발생한다 (관심사 분리).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PingService {

    /** Ping 응답 대기 한도(ms). 이 시간 안에 응답이 없으면 실패로 판정한다. */
    private static final int PING_TIMEOUT_MS = 1000;

    private final DeviceMapper deviceMapper;
    private final PingLogMapper pingLogMapper;
    private final IncidentService incidentService;

    /**
     * 활성화된 전체 장비를 대상으로 Ping 점검을 수행한다.
     * 설정된 주기(기본 30초)마다 스케줄러에 의해 호출된다.
     *
     * <p>[학습 포인트 - @Scheduled 설정]
     * - fixedDelayString: "이전 실행이 끝난 뒤" 지정 시간 후 다시 실행.
     *   장비가 많아 점검이 오래 걸려도 실행이 겹치지 않는다.
     *   (fixedRate였다면 시작 시각 기준이라 겹칠 수 있음)
     * - "${netwatch.monitoring.ping-interval-ms:30000}":
     *   application.yaml의 값을 읽고, 없으면 콜론 뒤 기본값(30000ms) 사용.
     *   숫자 리터럴 대신 String 버전(fixedDelayString)을 쓰는 이유는
     *   이런 프로퍼티 참조(${})가 문자열로만 가능하기 때문.
     * - 현재는 장비를 순차 점검한다. 장비 수가 늘어 주기 안에 못 끝나면
     *   병렬 처리(비동기)를 고려할 수 있다 — Phase 2 검토 사항.
     */
    @Scheduled(fixedDelayString = "${netwatch.monitoring.ping-interval-ms:30000}")
    public void pingAllDevices() {
        List<Device> devices = deviceMapper.findAllEnabled();
        for (Device device : devices) {
            pingDevice(device);
        }
    }

    /**
     * 단일 장비에 대해 Ping을 실행하고 결과를 저장한 뒤 상태를 갱신한다.
     *
     * <p>[학습 포인트 - InetAddress.isReachable()의 한계]
     * 자바 표준 API로는 raw ICMP 소켓을 직접 못 열기 때문에, 이 메서드는
     * 권한에 따라 ICMP Echo 또는 TCP 7번 포트(echo) 연결을 시도한다.
     * 즉 OS/권한에 따라 실제 ping 명령과 결과가 다를 수 있다.
     * 정밀한 ICMP가 필요해지면 외부 프로세스 호출이나 라이브러리 사용을 검토.
     *
     * @param device 점검할 장비
     */
    private void pingDevice(Device device) {
        // 응답 시간 측정 시작점. isReachable 자체는 소요 시간을 알려주지 않으므로
        // 호출 전후의 시각 차이로 계산한다
        long startTime = System.currentTimeMillis();
        boolean isSuccess = false;
        Integer responseTimeMs = null;
        String errorMessage = null;

        try {
            // InetAddress.isReachable로 지정된 타임아웃(1000ms) 내 응답 여부 확인
            // getByName(): 문자열 IP(또는 호스트명)를 InetAddress 객체로 변환
            InetAddress address = InetAddress.getByName(device.getIpAddress());
            isSuccess = address.isReachable(PING_TIMEOUT_MS);
            responseTimeMs = (int) (System.currentTimeMillis() - startTime);
        } catch (Exception e) {
            // 호스트 조회 실패(UnknownHostException), IO 오류 등은 모두 실패로 처리
            // isSuccess는 초기값 false 유지, responseTimeMs는 null 유지
            errorMessage = e.getMessage();
            log.warn("Ping 실패 - 장비: {} ({}), 오류: {}", device.getDeviceName(), device.getIpAddress(), e.getMessage());
        }

        // 결과 저장과 상태 갱신은 성공/실패 관계없이 항상 수행
        savePingLog(device.getDeviceId(), isSuccess, responseTimeMs, errorMessage);
        updateDeviceStatus(device, isSuccess);
    }

    /**
     * Ping 점검 결과를 로그로 저장한다.
     *
     * <p>성공이든 실패든 매 점검마다 1건씩 저장한다(append-only 이력).
     * 빌더 패턴으로 필요한 필드만 명시적으로 채워 가독성을 높였다.
     *
     * @param deviceId       장비 ID
     * @param isSuccess      점검 성공 여부
     * @param responseTimeMs 응답 시간(ms)
     * @param errorMessage   실패 시 오류 메시지
     */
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

    /**
     * Ping 결과에 따라 장비의 실패/성공 횟수와 상태(UP/DOWN)를 갱신하고,
     * 상태가 변경된 경우 장애 발생/복구를 처리한다.
     *
     * <p>[학습 포인트 - 상태 변경 감지 패턴]
     * "이전 상태"와 "새 상태"를 비교해서 달라진 순간에만 이벤트(장애/복구)를
     * 발생시킨다. 이렇게 하지 않으면 DOWN인 장비에 대해 30초마다
     * 계속 장애 알림이 발송되는 문제가 생긴다(알림 폭주 방지).
     *
     * @param device    대상 장비
     * @param isSuccess 이번 점검의 성공 여부
     */
    private void updateDeviceStatus(Device device, boolean isSuccess) {
        // DB 갱신 전에 이전 상태를 보관해 둔다 (변경 감지 비교용)
        String prevStatus = device.getStatus();
        int failCount;
        int successCount;
        String newStatus;

        if (isSuccess) {
            // 성공 시 실패 횟수 초기화, 성공 횟수 누적, 상태는 UP
            // "연속" 횟수이므로 반대쪽 카운트는 반드시 0으로 리셋한다
            failCount = 0;
            successCount = device.getSuccessCount() + 1;
            newStatus = "UP";
        } else {
            // 실패 시 실패 횟수 누적, 성공 횟수 초기화, 상태는 DOWN
            failCount = device.getFailCount() + 1;
            successCount = 0;
            newStatus = "DOWN";
        }

        deviceMapper.updatePingResult(device.getDeviceId(), failCount, successCount, newStatus);

        // 상태 변경 시 장애/복구 처리
        // UNKNOWN(첫 점검) → UP 전환도 "변경"이지만 UP이므로 복구 처리로 흘러간다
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
