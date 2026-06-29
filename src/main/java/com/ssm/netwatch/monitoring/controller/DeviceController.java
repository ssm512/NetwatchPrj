package com.ssm.netwatch.monitoring.controller;

import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.monitoring.service.DeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("devices", deviceService.findAll());
        return "monitoring/device-list";
    }

    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("device", new Device());
        return "monitoring/device-form";
    }

    @PostMapping("/new")
    public String register(@ModelAttribute Device device) {
        deviceService.register(device);
        return "redirect:/devices";
    }

    @GetMapping("/{deviceId}/edit")
    public String editForm(@PathVariable Long deviceId, Model model) {
        model.addAttribute("device", deviceService.findById(deviceId));
        return "monitoring/device-form";
    }

    @PostMapping("/{deviceId}/edit")
    public String update(@PathVariable Long deviceId, @ModelAttribute Device device) {
        device.setDeviceId(deviceId);
        deviceService.update(device);
        return "redirect:/devices";
    }

    @PostMapping("/{deviceId}/delete")
    public String delete(@PathVariable Long deviceId) {
        deviceService.delete(deviceId);
        return "redirect:/devices";
    }
}
