package com.ssm.netwatch.monitoring.mapper;

import com.ssm.netwatch.monitoring.domain.Device;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface DeviceMapper {

    List<Device> findAll();

    List<Device> findAllEnabled();

    Device findById(@Param("deviceId") Long deviceId);

    void insert(Device device);

    void update(Device device);

    void delete(@Param("deviceId") Long deviceId);

    void updateStatus(@Param("deviceId") Long deviceId,
                      @Param("status") String status);

    void updatePingResult(@Param("deviceId") Long deviceId,
                          @Param("failCount") int failCount,
                          @Param("successCount") int successCount,
                          @Param("status") String status);
}
