package com.ssm.netwatch.incident.mapper;

import com.ssm.netwatch.incident.domain.Incident;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * INCIDENTS 테이블에 대한 MyBatis 매퍼.
 *
 * <p>SQL은 src/main/resources/mapper/IncidentMapper.xml 에 작성한다.
 */
@Mapper
public interface IncidentMapper {

    /**
     * 장애 정보를 등록한다.
     *
     * <p>[학습 포인트] insert 직후 서비스에서 incident.getIncidentId()를
     * 사용하려면(로그 출력, 알림 연계 등) XML의 insert 문에
     * {@code useGeneratedKeys="true" keyProperty="incidentId"} 설정이 필요하다.
     * 이 설정이 있으면 DB가 생성한 PK를 MyBatis가 객체 필드에 되돌려 넣어준다.
     *
     * @param incident 등록할 장애 정보
     */
    void insert(Incident incident);

    /**
     * 특정 장비의 OPEN 상태 장애를 조회한다.
     *
     * <p>WHERE device_id = ? AND incident_status = 'OPEN' 조회.
     * "장비당 OPEN 장애는 최대 1건" 규칙 위에서 동작하므로 단건 반환이다.
     * 중복 장애 생성 방지와 복구 대상 찾기 양쪽에서 사용된다.
     *
     * @param deviceId 장비 ID
     * @return OPEN 상태 장애, 없으면 null
     */
    Incident findOpenByDeviceId(@Param("deviceId") Long deviceId);

    /**
     * 전체 장애 목록을 조회한다.
     *
     * <p>장애 이력 화면용. 최신 장애부터 보이도록 XML에서
     * ORDER BY started_at DESC 정렬을 권장.
     *
     * @return 장애 목록
     */
    List<Incident> findAll();

    /**
     * 특정 장비의 장애 목록을 조회한다.
     *
     * <p>장비 상세 화면에서 해당 장비의 장애 이력을 보여주는 용도.
     *
     * @param deviceId 장비 ID
     * @return 장애 목록
     */
    List<Incident> findByDeviceId(@Param("deviceId") Long deviceId);

    /**
     * 장애를 CLOSED 상태로 갱신한다.
     *
     * <p>incident_status, recovered_at, duration_seconds 컬럼을 갱신하는 UPDATE.
     * 값 계산(지속 시간 등)은 서비스에서 마친 뒤 완성된 객체를 넘긴다 —
     * SQL은 저장만 담당하고 비즈니스 계산은 자바 코드에 두는 역할 분담.
     *
     * @param incident 갱신할 장애 정보
     */
    void close(Incident incident);
}
