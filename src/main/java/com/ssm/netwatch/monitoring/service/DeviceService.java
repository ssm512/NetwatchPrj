package com.ssm.netwatch.monitoring.service;

import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.monitoring.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 장비 등록/조회/수정/삭제를 담당하는 서비스.
 *
 * <p>[학습 포인트 - 왜 매퍼를 바로 안 쓰고 서비스를 거치나]
 * 지금은 매퍼 호출을 그대로 위임(delegate)만 해서 얇아 보이지만,
 * 계층을 나눠두면 나중에 검증(IP 중복 체크), 트랜잭션(@Transactional),
 * 상태 초기화 같은 비즈니스 규칙이 생겼을 때 컨트롤러를 건드리지 않고
 * 이 계층에만 추가하면 된다. 계층 구조:
 * Controller(HTTP 처리) → Service(비즈니스 로직) → Mapper(DB 접근).
 */
@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceMapper deviceMapper;

    /**
     * 전체 장비 목록을 조회한다.
     *
     * @return 장비 목록
     */
    public List<Device> findAll() {
        return deviceMapper.findAll();
    }

    /**
     * ID로 장비를 조회한다.
     *
     * <p>존재하지 않는 ID면 null을 반환한다(매퍼의 동작을 그대로 전달).
     * 호출부(컨트롤러)에서 null 처리에 유의해야 한다.
     *
     * @param deviceId 장비 ID
     * @return 장비 정보
     */
    public Device findById(Long deviceId) {
        return deviceMapper.findById(deviceId);
    }

    /**
     * SERVER 타입 장비 목록을 조회한다.
     *
     * <p>웹사이트 등록/수정 화면의 연결 서버 선택 목록용. (WEB-05)
     *
     * @return SERVER 타입 장비 목록
     */
    public List<Device> findServers() {
        return deviceMapper.findServers();
    }

    /**
     * 네트워크 장비(ROUTER, SWITCH, FIREWALL) 목록을 조회한다.
     *
     * <p>장비 등록/수정 화면의 상위 장비 선택 목록용. (WEB-06)
     *
     * @return 네트워크 장비 목록
     */
    public List<Device> findNetworkDevices() {
        return deviceMapper.findNetworkDevices();
    }

    /**
     * 새 장비를 등록한다.
     *
     * <p>status의 초기값(UNKNOWN)은 DB 컬럼 DEFAULT로 처리되며,
     * 첫 Ping 점검 시 UP/DOWN으로 갱신된다.
     *
     * @param device 등록할 장비 정보
     */
    public void register(Device device) {
        deviceMapper.insert(device);
    }

    /**
     * 장비 정보를 수정한다.
     *
     * @param device 수정할 장비 정보
     */
    public void update(Device device) {
        deviceMapper.update(device);
    }

    /**
     * 장비를 삭제한다.
     *
     * <p>Ping 로그나 장애 이력이 있는 장비는 FK 제약(ON DELETE RESTRICT)으로
     * 삭제가 거부된다. 이 경우 예외는 GlobalExceptionHandler에서 처리된다.
     *
     * @param deviceId 삭제할 장비 ID
     */
    public void delete(Long deviceId) {
        deviceMapper.delete(deviceId);
    }
}
