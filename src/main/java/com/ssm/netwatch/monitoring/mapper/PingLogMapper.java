package com.ssm.netwatch.monitoring.mapper;

import com.ssm.netwatch.monitoring.domain.PingLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PingLogMapper {

    void insert(PingLog pingLog);

    List<PingLog> findRecentByDeviceId(@Param("deviceId") Long deviceId,
                                       @Param("limit") int limit);
}
