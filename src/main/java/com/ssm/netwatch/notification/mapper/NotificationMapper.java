package com.ssm.netwatch.notification.mapper;

import com.ssm.netwatch.notification.domain.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * NOTIFICATIONS 테이블에 대한 MyBatis 매퍼.
 *
 * <p>알림 이력도 append-only 데이터라 INSERT/SELECT만 존재한다.
 * SQL은 src/main/resources/mapper/NotificationMapper.xml 에 작성한다.
 */
@Mapper
public interface NotificationMapper {

    /**
     * 알림 발송 이력을 등록한다.
     *
     * <p>NotificationService.send()가 발송 시도 후(성공/실패 무관) 호출한다.
     *
     * @param notification 등록할 알림 정보
     */
    void insert(Notification notification);

    /**
     * 전체 알림 목록을 조회한다.
     *
     * <p>알림 이력 화면용. 최신순 정렬(ORDER BY created_at DESC)을 권장.
     *
     * @return 알림 목록
     */
    List<Notification> findAll();

    /**
     * 특정 장비의 알림 목록을 조회한다.
     *
     * @param deviceId 장비 ID
     * @return 알림 목록
     */
    List<Notification> findByDeviceId(@Param("deviceId") Long deviceId);
}
