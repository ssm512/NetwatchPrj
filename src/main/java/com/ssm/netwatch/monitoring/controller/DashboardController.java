package com.ssm.netwatch.monitoring.controller;

import com.ssm.netwatch.diagnosis.domain.Diagnosis;
import com.ssm.netwatch.diagnosis.service.DiagnosisService;
import com.ssm.netwatch.monitoring.domain.Device;
import com.ssm.netwatch.monitoring.service.DeviceService;
import com.ssm.netwatch.website.domain.HttpCheckLog;
import com.ssm.netwatch.website.domain.Website;
import com.ssm.netwatch.website.service.WebsiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
    private final WebsiteService websiteService;
    private final DiagnosisService diagnosisService;

    /**
     * 전체 장비·웹사이트 현황과 종합 진단 결과를 조회하여 대시보드에 표시한다.
     *
     * <p>[학습 포인트]
     * - UP/DOWN 개수 등 요약 수치는 별도 쿼리 없이, 뷰(Thymeleaf)에서
     *   devices 리스트를 집계하거나 여기서 계산해 추가할 수 있다.
     * - "now"를 모델로 넘기는 이유: 화면에 "조회 기준 시각"을 표시하기 위함.
     *   Thymeleaf 3.1에서는 템플릿에서 서버 시각을 직접 얻기 어렵기 때문에
     *   컨트롤러에서 명시적으로 전달한다(GlobalModelAdvice의 currentUri와 같은 맥락).
     * - Map을 모델로 넘기는 이유: 웹사이트별 연결 서버/상위 장비/최근 진단을
     *   뷰에서 ID로 바로 찾을 수 있게(devicesById[id]) 조인 없이 연결한다.
     *   대상 수가 적은 소규모 환경 전제의 단순한 방식.
     *
     * @param model 뷰에 전달할 모델
     * @return 대시보드 뷰 이름
     */
    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<Device> devices = deviceService.findAll();
        List<Website> websites = websiteService.findAll();

        // 웹사이트별 연결 서버/상위 장비 상태 표시용 (DASH-06)
        Map<Long, Device> devicesById = new HashMap<>();
        for (Device device : devices) {
            devicesById.put(device.getDeviceId(), device);
        }

        // 웹사이트별 최근 진단과 최근 응답 시간 (DASH-05, DASH-06)
        Map<Long, Diagnosis> latestDiagnoses = new HashMap<>();
        Map<Long, Integer> lastResponseTimes = new HashMap<>();
        for (Website website : websites) {
            Diagnosis diagnosis = diagnosisService.findLatestByWebsiteId(website.getWebsiteId());
            if (diagnosis != null) {
                latestDiagnoses.put(website.getWebsiteId(), diagnosis);
            }
            List<HttpCheckLog> recentLogs = websiteService.findRecentLogs(website.getWebsiteId(), 1);
            if (!recentLogs.isEmpty() && recentLogs.get(0).getResponseTimeMs() != null) {
                lastResponseTimes.put(website.getWebsiteId(), recentLogs.get(0).getResponseTimeMs());
            }
        }

        model.addAttribute("devices", devices);
        model.addAttribute("websites", websites);
        model.addAttribute("devicesById", devicesById);
        model.addAttribute("latestDiagnoses", latestDiagnoses);
        model.addAttribute("lastResponseTimes", lastResponseTimes);
        model.addAttribute("now", LocalDateTime.now());
        return "monitoring/dashboard";
    }
}
