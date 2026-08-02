package com.ssm.netwatch.incident.mapper;

import com.ssm.netwatch.incident.domain.WebsiteIncident;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * WEBSITE_INCIDENTS 테이블에 대한 MyBatis 매퍼.
 *
 * <p>SQL은 src/main/resources/mapper/incident/WebsiteIncidentMapper.xml 에 작성한다.
 */
@Mapper
public interface WebsiteIncidentMapper {

    /**
     * 특정 웹사이트의 OPEN 상태 장애를 조회한다.
     *
     * @param websiteId 웹사이트 ID
     * @return OPEN 장애, 없으면 null
     */
    WebsiteIncident findOpenByWebsiteId(@Param("websiteId") Long websiteId);

    /**
     * 웹사이트 장애를 등록한다.
     *
     * @param websiteIncident 등록할 장애 정보
     */
    void insert(WebsiteIncident websiteIncident);

    /**
     * 웹사이트 장애를 종료(CLOSED) 처리한다.
     *
     * @param websiteIncident 종료할 장애 정보 (복구 시각, 지속 시간 포함)
     */
    void close(WebsiteIncident websiteIncident);

    /**
     * 전체 웹사이트 장애 목록을 조회한다.
     *
     * @return 장애 목록
     */
    List<WebsiteIncident> findAll();

    /**
     * 특정 웹사이트의 장애 목록을 조회한다.
     *
     * @param websiteId 웹사이트 ID
     * @return 장애 목록
     */
    List<WebsiteIncident> findByWebsiteId(@Param("websiteId") Long websiteId);
}
