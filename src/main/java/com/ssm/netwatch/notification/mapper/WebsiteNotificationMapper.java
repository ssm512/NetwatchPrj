package com.ssm.netwatch.notification.mapper;

import com.ssm.netwatch.notification.domain.WebsiteNotification;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * WEBSITE_NOTIFICATIONS 테이블에 대한 MyBatis 매퍼.
 *
 * <p>SQL은 src/main/resources/mapper/notification/WebsiteNotificationMapper.xml 에 작성한다.
 */
@Mapper
public interface WebsiteNotificationMapper {

    /**
     * 웹사이트 알림 발송 이력을 저장한다.
     *
     * @param websiteNotification 저장할 알림 이력
     */
    void insert(WebsiteNotification websiteNotification);

    /**
     * 전체 웹사이트 알림 목록을 조회한다.
     *
     * @return 알림 목록
     */
    List<WebsiteNotification> findAll();
}
