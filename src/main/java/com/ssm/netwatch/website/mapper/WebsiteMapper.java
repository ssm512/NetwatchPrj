package com.ssm.netwatch.website.mapper;

import com.ssm.netwatch.website.domain.Website;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * WEBSITES 테이블에 대한 MyBatis 매퍼.
 *
 * <p>SQL은 src/main/resources/mapper/website/WebsiteMapper.xml 에 작성한다.
 */
@Mapper
public interface WebsiteMapper {

    /**
     * 전체 웹사이트 목록을 조회한다.
     *
     * @return 웹사이트 목록
     */
    List<Website> findAll();

    /**
     * 활성화된(모니터링 대상) 웹사이트 목록을 조회한다.
     *
     * @return 활성화된 웹사이트 목록
     */
    List<Website> findAllEnabled();

    /**
     * ID로 웹사이트를 조회한다.
     *
     * @param websiteId 웹사이트 ID
     * @return 웹사이트 정보, 없으면 null
     */
    Website findById(@Param("websiteId") Long websiteId);

    /**
     * 웹사이트를 등록한다.
     *
     * @param website 등록할 웹사이트 정보
     */
    void insert(Website website);

    /**
     * 웹사이트 정보를 수정한다.
     *
     * @param website 수정할 웹사이트 정보
     */
    void update(Website website);

    /**
     * 웹사이트를 삭제한다.
     *
     * @param websiteId 삭제할 웹사이트 ID
     */
    void delete(@Param("websiteId") Long websiteId);

    /**
     * HTTP 검사 결과에 따라 웹사이트의 실패/성공 횟수와 상태를 갱신한다.
     *
     * @param websiteId    웹사이트 ID
     * @param failCount    연속 실패 횟수
     * @param successCount 연속 성공 횟수
     * @param status       변경할 상태
     */
    void updateHttpResult(@Param("websiteId") Long websiteId,
                          @Param("failCount") int failCount,
                          @Param("successCount") int successCount,
                          @Param("status") String status);
}
