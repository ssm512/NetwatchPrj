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

/**
 * 장애 발생/복구 처리 및 조회를 담당하는 서비스.
 *
 * <p>기능 패키지 간 협력 관계의 중심:
 * monitoring(PingService)이 상태 변화를 "감지"해서 이 서비스를 호출하면,
 * 여기서 장애를 "기록"(INCIDENTS)하고 notification에 "알림"을 위임한다.
 * 감지 → 기록 → 알림의 단방향 흐름이라 순환 의존이 생기지 않는다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class IncidentService {

    private final IncidentMapper incidentMapper;
    private final NotificationService notificationService;

    /**
     * 장비 DOWN 감지 시 호출 — OPEN 상태 장애가 없을 때만 신규 생성한다.
     *
     * <p>[학습 포인트 - 멱등성(idempotency)]
     * 같은 장비에서 DOWN이 여러 번 감지되어도 장애는 1건만 생기도록
     * "이미 OPEN 장애가 있으면 그대로 반환"하는 방어 로직을 둔다.
     * PingService가 상태 변경 시에만 호출하긴 하지만, 서비스 스스로도
     * 중복을 막아두면 호출 측 실수에 안전하다.
     *
     * @param device DOWN 상태로 감지된 장비
     * @return 신규 생성된 장애, 이미 OPEN 상태 장애가 있으면 기존 장애
     */
    public Incident handleDeviceDown(Device device) {
        Incident existing = incidentMapper.findOpenByDeviceId(device.getDeviceId());
        if (existing != null) {
            return existing;  // 이미 OPEN 장애 존재 — 중복 생성/중복 알림 방지
        }

        // 필요한 필드만 채운다. incidentId는 DB가 생성하고,
        // recoveredAt/durationSeconds는 복구 시점에 채워진다
        Incident incident = Incident.builder()
                .deviceId(device.getDeviceId())
                .incidentStatus("OPEN")
                .startedAt(LocalDateTime.now())
                .reason("Ping 응답 없음")
                .build();

        incidentMapper.insert(incident);
        // incidentId 출력은 XML insert에 useGeneratedKeys 설정이 있어야 유효하다
        log.info("장애 생성 - 장비: {} (incidentId: {})", device.getDeviceName(), incident.getIncidentId());

        // 기록을 마친 뒤 알림 발송을 위임 (알림 성공/실패는 notification 쪽 책임)
        notificationService.sendDownAlert(device, incident);
        return incident;
    }

    /**
     * 장비 복구 감지 시 호출 — OPEN 장애를 CLOSED로 처리한다.
     *
     * @param device 복구된 장비
     */
    public void handleDeviceRecovered(Device device) {
        Incident incident = incidentMapper.findOpenByDeviceId(device.getDeviceId());
        if (incident == null) {
            // 처리할 OPEN 장애 없음 — 예: 등록 직후 UNKNOWN → UP 전환처럼
            // 장애가 없었는데 "복구" 이벤트가 온 경우. 조용히 무시한다
            return;
        }

        // 장애 시작 시각부터 현재까지 지속 시간(초) 계산
        // ChronoUnit.SECONDS.between(a, b): 두 시각의 차이를 초 단위로 반환 (java.time API)
        LocalDateTime recoveredAt = LocalDateTime.now();
        long durationSeconds = ChronoUnit.SECONDS.between(incident.getStartedAt(), recoveredAt);

        // 조회한 객체의 상태를 갱신한 뒤 통째로 매퍼에 넘긴다
        incident.setIncidentStatus("CLOSED");
        incident.setRecoveredAt(recoveredAt);
        incident.setDurationSeconds(durationSeconds);

        incidentMapper.close(incident);
        log.info("장애 복구 - 장비: {} (incidentId: {}, 지속: {}초)", device.getDeviceName(), incident.getIncidentId(), durationSeconds);

        notificationService.sendRecoveryAlert(device, incident);
    }

    /**
     * 전체 장애 목록을 조회한다.
     *
     * @return 장애 목록
     */
    public List<Incident> findAll() {
        return incidentMapper.findAll();
    }

    /**
     * 특정 장비의 장애 목록을 조회한다.
     *
     * @param deviceId 장비 ID
     * @return 장애 목록
     */
    public List<Incident> findByDeviceId(Long deviceId) {
        return incidentMapper.findByDeviceId(deviceId);
    }
}
