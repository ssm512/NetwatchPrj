package com.ssm.netwatch.website.mapper;

import com.ssm.netwatch.website.domain.HttpCheckLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * HTTP_CHECK_LOGS 테이블에 대한 MyBatis 매퍼.
 *
 * <p>SQL은 src/main/resources/mapper/website/HttpCheckLogMapper.xml 에 작성한다.
 */
@Mapper
public interface HttpCheckLogMapper {

    /**
     * HTTP 검사 결과 로그를 저장한다.
     *
     * @param httpCheckLog 저장할 검사 결과
     */
    void insert(HttpCheckLog httpCheckLog);

    /**
     * 특정 웹사이트의 최근 HTTP 검사 결과를 조회한다.
     *
     * <p>대시보드의 최근 응답 시간 표시(DASH-05) 용도.
     * (website_id, checked_at) 복합 인덱스로 로그가 쌓여도 조회가 빠르다.
     *
     * @param websiteId 웹사이트 ID
     * @param limit     조회할 최대 건수
     * @return HTTP 검사 결과 목록
     */
    List<HttpCheckLog> findRecentByWebsiteId(@Param("websiteId") Long websiteId,
                                             @Param("limit") int limit);
}
