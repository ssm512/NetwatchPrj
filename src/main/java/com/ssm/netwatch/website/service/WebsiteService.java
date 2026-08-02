package com.ssm.netwatch.website.service;

import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.monitoring.mapper.DeviceMapper;
import com.ssm.netwatch.website.domain.HttpCheckLog;
import com.ssm.netwatch.website.domain.Website;
import com.ssm.netwatch.website.mapper.HttpCheckLogMapper;
import com.ssm.netwatch.website.mapper.WebsiteMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 웹사이트 등록/조회/수정/삭제를 담당하는 서비스. (WEB-01~05)
 *
 * <p>DeviceService와 같은 역할 분담 — CRUD는 여기서,
 * 주기 검사와 상태 판정은 HttpCheckService가 담당한다.
 */
@Service
@RequiredArgsConstructor
public class WebsiteService {

    private final WebsiteMapper websiteMapper;
    private final DeviceMapper deviceMapper;
    private final HttpCheckLogMapper httpCheckLogMapper;

    /**
     * 전체 웹사이트 목록을 조회한다.
     *
     * @return 웹사이트 목록
     */
    public List<Website> findAll() {
        return websiteMapper.findAll();
    }

    /**
     * ID로 웹사이트를 조회한다.
     *
     * @param websiteId 웹사이트 ID
     * @return 웹사이트 정보
     */
    public Website findById(Long websiteId) {
        return websiteMapper.findById(websiteId);
    }

    /**
     * 새 웹사이트를 등록한다.
     *
     * <p>status의 초기값(UNKNOWN)은 INSERT SQL에서 고정 처리되며,
     * 첫 HTTP 점검 시 UP/WARNING/DOWN으로 갱신된다.
     *
     * @param website 등록할 웹사이트 정보
     */
    public void register(Website website) {
        validateServerDevice(website.getServerDeviceId());
        websiteMapper.insert(website);
    }

    /**
     * 웹사이트 정보를 수정한다.
     *
     * @param website 수정할 웹사이트 정보
     */
    public void update(Website website) {
        validateServerDevice(website.getServerDeviceId());
        websiteMapper.update(website);
    }

    /**
     * 웹사이트를 삭제한다.
     *
     * <p>HTTP 검사 로그나 장애 이력이 있는 웹사이트는 FK 제약으로
     * 삭제가 거부된다. 이 경우 예외는 GlobalExceptionHandler에서 처리된다.
     *
     * @param websiteId 삭제할 웹사이트 ID
     */
    public void delete(Long websiteId) {
        websiteMapper.delete(websiteId);
    }

    /**
     * 특정 웹사이트의 최근 HTTP 검사 결과를 조회한다.
     *
     * <p>대시보드의 최근 응답 시간 표시(DASH-05) 용도.
     *
     * @param websiteId 웹사이트 ID
     * @param limit     조회할 최대 건수
     * @return HTTP 검사 결과 목록
     */
    public List<HttpCheckLog> findRecentLogs(Long websiteId, int limit) {
        return httpCheckLogMapper.findRecentByWebsiteId(websiteId, limit);
    }

    /**
     * 연결 서버 검증 — 지정된 경우 실제 존재하는 SERVER 타입 장비인지 확인한다. (WEB-05)
     *
     * <p>server_device_id가 SERVER 타입인지는 DB 제약으로 강제할 수 없으므로
     * 애플리케이션 계층에서 검증한다. 화면의 선택 목록도 SERVER 타입만 제공하지만,
     * 폼 값 조작에 대비해 서버 측에서 한 번 더 확인한다.
     *
     * @param serverDeviceId 연결할 서버 장비 ID (null이면 미연결로 통과)
     */
    private void validateServerDevice(Long serverDeviceId) {
        if (serverDeviceId == null) {
            return;
        }
        Device device = deviceMapper.findById(serverDeviceId);
        if (device == null || !"SERVER".equals(device.getDeviceType())) {
            throw new IllegalArgumentException("연결 서버는 SERVER 타입 장비여야 합니다. deviceId=" + serverDeviceId);
        }
    }
}
