package com.ssm.netwatch.monitoring.service;

import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.monitoring.mapper.DeviceMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DeviceService {

    private final DeviceMapper deviceMapper;

    public List<Device> findAll() {
        return deviceMapper.findAll();
    }

    public Device findById(Long deviceId) {
        return deviceMapper.findById(deviceId);
    }

    public void register(Device device) {
        deviceMapper.insert(device);
    }

    public void update(Device device) {
        deviceMapper.update(device);
    }

    public void delete(Long deviceId) {
        deviceMapper.delete(deviceId);
    }
}
