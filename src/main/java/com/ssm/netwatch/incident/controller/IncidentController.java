package com.ssm.netwatch.incident.controller;

import com.ssm.netwatch.incident.service.IncidentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;

    @GetMapping
    public String list(Model model) {
        model.addAttribute("incidents", incidentService.findAll());
        return "incident/incident-list";
    }
}
