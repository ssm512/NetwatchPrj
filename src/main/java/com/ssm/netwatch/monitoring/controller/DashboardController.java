package com.ssm.netwatch.monitoring.controller;

import com.ssm.netwatch.monitoring.service.DeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final DeviceService deviceService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("devices", deviceService.findAll());
        return "monitoring/dashboard";
    }
}
