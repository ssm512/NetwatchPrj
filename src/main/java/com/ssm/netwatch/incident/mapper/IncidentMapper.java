package com.ssm.netwatch.incident.mapper;

import com.ssm.netwatch.incident.domain.Incident;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface IncidentMapper {

    void insert(Incident incident);

    Incident findOpenByDeviceId(@Param("deviceId") Long deviceId);

    List<Incident> findAll();

    List<Incident> findByDeviceId(@Param("deviceId") Long deviceId);

    void close(Incident incident);
}
