package com.ssm.netwatch.website.controller;

import com.ssm.netwatch.monitoring.service.DeviceService;
import com.ssm.netwatch.website.domain.Website;
import com.ssm.netwatch.website.service.WebsiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 웹사이트 등록/조회/수정/삭제 화면 요청을 처리하는 컨트롤러. (WEB-01~04)
 *
 * <p>DeviceController와 같은 SSR 패턴 — 조회는 GET, 폼 제출은 POST,
 * 등록/수정은 별도 페이지, POST 후 PRG 리다이렉트.
 */
@Controller
@RequestMapping("/websites")
@RequiredArgsConstructor
public class WebsiteController {

    private final WebsiteService websiteService;
    private final DeviceService deviceService;

    /**
     * 전체 웹사이트 목록을 조회하여 화면에 표시한다.
     *
     * @param model 뷰에 전달할 모델
     * @return 웹사이트 목록 뷰 이름
     */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("websites", websiteService.findAll());
        return "website/website-list";
    }

    /**
     * 웹사이트 등록 폼 화면을 표시한다.
     *
     * @param model 뷰에 전달할 모델
     * @return 웹사이트 등록 폼 뷰 이름
     */
    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("website", new Website());
        // 연결 서버 선택 목록 (WEB-05)
        model.addAttribute("servers", deviceService.findServers());
        return "website/website-form";
    }

    /**
     * 새 웹사이트를 등록한다.
     *
     * @param website 등록할 웹사이트 정보
     * @return 웹사이트 목록으로 리다이렉트
     */
    @PostMapping("/new")
    public String register(@ModelAttribute Website website) {
        websiteService.register(website);
        return "redirect:/websites";
    }

    /**
     * 웹사이트 수정 폼 화면을 표시한다.
     *
     * @param websiteId 수정할 웹사이트 ID
     * @param model     뷰에 전달할 모델
     * @return 웹사이트 수정 폼 뷰 이름
     */
    @GetMapping("/{websiteId}/edit")
    public String editForm(@PathVariable Long websiteId, Model model) {
        model.addAttribute("website", websiteService.findById(websiteId));
        // 연결 서버 선택 목록 (WEB-05)
        model.addAttribute("servers", deviceService.findServers());
        return "website/website-form";
    }

    /**
     * 웹사이트 정보를 수정한다.
     *
     * @param websiteId 수정할 웹사이트 ID
     * @param website   수정할 웹사이트 정보
     * @return 웹사이트 목록으로 리다이렉트
     */
    @PostMapping("/{websiteId}/edit")
    public String update(@PathVariable Long websiteId, @ModelAttribute Website website) {
        website.setWebsiteId(websiteId);
        websiteService.update(website);
        return "redirect:/websites";
    }

    /**
     * 웹사이트를 삭제한다.
     *
     * @param websiteId 삭제할 웹사이트 ID
     * @return 웹사이트 목록으로 리다이렉트
     */
    @PostMapping("/{websiteId}/delete")
    public String delete(@PathVariable Long websiteId) {
        websiteService.delete(websiteId);
        return "redirect:/websites";
    }
}
