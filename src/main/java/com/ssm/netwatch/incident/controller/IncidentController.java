package com.ssm.netwatch.incident.controller;

import com.ssm.netwatch.incident.service.IncidentService;
import com.ssm.netwatch.incident.service.WebsiteIncidentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 장애 이력 화면 요청을 처리하는 컨트롤러.
 *
 * <p>장애의 생성/종료는 사용자가 아닌 시스템(PingService → IncidentService)이
 * 수행하므로, 이 컨트롤러에는 조회(GET)만 있고 등록/수정(POST)이 없다.
 * 컨트롤러 구성만 봐도 "장애는 읽기 전용 화면"이라는 설계가 드러난다.
 */
@Controller
@RequestMapping("/incidents")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentService incidentService;
    private final WebsiteIncidentService websiteIncidentService;

    /**
     * 전체 장애 목록을 조회하여 화면에 표시한다.
     *
     * <p>GET /incidents 에 매핑된다(클래스 레벨 @RequestMapping 경로).
     * SecurityConfig에서 /incidents/** 는 인증 필요 URL로 지정되어 있다.
     * 장비 장애와 웹사이트 장애(INC-04)는 별도 테이블이므로 각각 조회해
     * 한 화면에 섹션으로 나눠 표시한다.
     *
     * @param model 뷰에 전달할 모델
     * @return 장애 목록 뷰 이름
     */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("incidents", incidentService.findAll());
        model.addAttribute("websiteIncidents", websiteIncidentService.findAll());
        return "incident/incident-list";
    }
}
