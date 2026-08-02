package com.ssm.netwatch.monitoring.mapper;

import com.ssm.netwatch.monitoring.domain.Device;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * DEVICES 테이블에 대한 MyBatis 매퍼.
 *
 * <p>SQL은 src/main/resources/mapper/DeviceMapper.xml 에 작성한다.
 *
 * <p>[학습 포인트 - {@code @Param}]
 * 파라미터가 2개 이상이면 MyBatis가 이름을 알 수 없으므로
 * {@code @Param("이름")}으로 명시해야 XML에서 #{이름}으로 참조할 수 있다.
 * 파라미터가 1개면 생략 가능하지만, 이 매퍼처럼 명시해 두면 더 명확하다.
 * (객체 1개를 넘기는 insert/update는 필드명으로 바로 접근 가능해서 불필요)
 */
@Mapper
public interface DeviceMapper {

    /**
     * 전체 장비 목록을 조회한다.
     *
     * <p>반환 타입이 List면 MyBatis가 각 행을 Device로 매핑해 리스트로 모아준다.
     * 결과가 0건이면 null이 아니라 빈 리스트를 반환한다(단건 조회와 다른 점).
     *
     * @return 장비 목록
     */
    List<Device> findAll();

    /**
     * 활성화된(모니터링 대상) 장비 목록을 조회한다.
     *
     * <p>WHERE enabled = true 조건이 붙은 조회. PingService가 점검 주기마다
     * 호출하므로, 비활성 장비를 DB 단계에서 걸러 불필요한 Ping을 줄인다.
     *
     * @return 활성화된 장비 목록
     */
    List<Device> findAllEnabled();

    /**
     * ID로 장비를 조회한다.
     *
     * @param deviceId 장비 ID
     * @return 장비 정보, 없으면 null
     */
    Device findById(@Param("deviceId") Long deviceId);

    /**
     * 장비를 등록한다.
     *
     * <p>파라미터가 객체이므로 XML에서 #{deviceName}, #{ipAddress}처럼
     * 필드명으로 바로 접근한다. PK(device_id)는 BIGSERIAL이 자동 생성.
     *
     * @param device 등록할 장비 정보
     */
    void insert(Device device);

    /**
     * 장비 정보를 수정한다.
     *
     * <p>device.deviceId를 WHERE 조건으로, 나머지 필드를 SET 절에 사용한다.
     *
     * @param device 수정할 장비 정보
     */
    void update(Device device);

    /**
     * 장비를 삭제한다.
     *
     * <p>주의: PING_LOGS, INCIDENTS가 이 장비를 FK로 참조하며
     * ON DELETE RESTRICT 정책이므로, 이력이 있는 장비는 DB가 삭제를 거부한다
     * (외래키 제약 위반 예외 발생).
     *
     * @param deviceId 삭제할 장비 ID
     */
    void delete(@Param("deviceId") Long deviceId);

    /**
     * SERVER 타입 장비 목록을 조회한다.
     *
     * <p>웹사이트 등록/수정 화면에서 연결 서버 선택 목록으로 사용한다. (WEB-05)
     *
     * @return SERVER 타입 장비 목록
     */
    List<Device> findServers();

    /**
     * 네트워크 장비(ROUTER, SWITCH, FIREWALL) 목록을 조회한다.
     *
     * <p>장비 등록/수정 화면에서 서버의 상위 장비 선택 목록으로 사용한다. (WEB-06)
     *
     * @return 네트워크 장비 목록
     */
    List<Device> findNetworkDevices();

    /**
     * 장비 상태를 갱신한다.
     *
     * <p>status 컬럼만 바꾸는 부분 UPDATE. 전체 필드를 덮어쓰는 update()와 달리
     * 필요한 컬럼만 갱신하는 전용 메서드를 두면 의도가 명확하고 실수가 줄어든다.
     *
     * @param deviceId 장비 ID
     * @param status   변경할 상태
     */
    void updateStatus(@Param("deviceId") Long deviceId,
                      @Param("status") String status);

    /**
     * Ping 점검 결과에 따라 장비의 실패/성공 횟수와 상태를 갱신한다.
     *
     * <p>PingService.updateDeviceStatus()에서 매 점검마다 호출된다.
     * 세 컬럼(fail_count, success_count, status)을 한 번의 UPDATE로 갱신해
     * DB 왕복을 1회로 줄인다.
     *
     * @param deviceId     장비 ID
     * @param failCount    연속 실패 횟수
     * @param successCount 연속 성공 횟수
     * @param status       변경할 상태
     */
    void updatePingResult(@Param("deviceId") Long deviceId,
                          @Param("failCount") int failCount,
                          @Param("successCount") int successCount,
                          @Param("status") String status);
}
