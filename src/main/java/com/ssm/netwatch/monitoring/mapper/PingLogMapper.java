package com.ssm.netwatch.monitoring.mapper;

import com.ssm.netwatch.monitoring.domain.PingLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * PING_LOGS 테이블에 대한 MyBatis 매퍼.
 *
 * <p>이력 테이블 특성상 INSERT와 SELECT만 있고 UPDATE/DELETE가 없다.
 * SQL은 src/main/resources/mapper/PingLogMapper.xml 에 작성한다.
 */
@Mapper
public interface PingLogMapper {

    /**
     * Ping 점검 결과를 등록한다.
     *
     * <p>PingService가 매 점검(성공/실패 무관)마다 호출한다.
     * PK(ping_log_id)는 BIGSERIAL 자동 생성이므로 객체에 담지 않아도 된다.
     *
     * @param pingLog 등록할 점검 결과
     */
    void insert(PingLog pingLog);

    /**
     * 특정 장비의 최근 Ping 점검 결과를 조회한다.
     *
     * <p>XML에서 ORDER BY checked_at DESC LIMIT #{limit} 형태로 구현한다.
     * 장비 상세 화면에서 최근 점검 이력이나 응답 시간 추이를 보여주는 용도.
     * (deviceId, checked_at) 복합 인덱스가 있어야 로그가 쌓여도 조회가 빠르다.
     *
     * @param deviceId 장비 ID
     * @param limit    조회할 최대 건수
     * @return Ping 점검 결과 목록
     */
    List<PingLog> findRecentByDeviceId(@Param("deviceId") Long deviceId,
                                       @Param("limit") int limit);
}
