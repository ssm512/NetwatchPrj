package com.ssm.netwatch.notification.mapper;

import com.ssm.netwatch.notification.domain.Notification;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface NotificationMapper {

    void insert(Notification notification);

    List<Notification> findAll();

    List<Notification> findByDeviceId(@Param("deviceId") Long deviceId);
}
