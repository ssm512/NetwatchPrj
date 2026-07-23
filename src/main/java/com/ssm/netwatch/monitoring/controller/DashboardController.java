package com.ssm.netwatch.monitoring.controller;

import com.ssm.netwatch.monitoring.service.DeviceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDateTime;

/**
 * 대시보드 화면 요청을 처리하는 컨트롤러.
 *
 * <p>로그인 성공 시 SecurityConfig의 성공 핸들러가 /dashboard 로
 * 리다이렉트하므로, 사실상 로그인 후 첫 화면이 이 컨트롤러다.
 */
@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final DeviceService deviceService;

    /**
     * 전체 장비 현황을 조회하여 대시보드에 표시한다.
     *
     * <p>[학습 포인트]
     * - UP/DOWN 개수 등 요약 수치는 별도 쿼리 없이, 뷰(Thymeleaf)에서
     *   devices 리스트를 집계하거나 여기서 계산해 추가할 수 있다.
     * - "now"를 모델로 넘기는 이유: 화면에 "조회 기준 시각"을 표시하기 위함.
     *   Thymeleaf 3.1에서는 템플릿에서 서버 시각을 직접 얻기 어렵기 때문에
     *   컨트롤러에서 명시적으로 전달한다(GlobalModelAdvice의 currentUri와 같은 맥락).
     *
     * @param model 뷰에 전달할 모델
     * @return 대시보드 뷰 이름
     */
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("devices", deviceService.findAll());
        model.addAttribute("now", LocalDateTime.now());
        return "monitoring/dashboard";
    }
}
