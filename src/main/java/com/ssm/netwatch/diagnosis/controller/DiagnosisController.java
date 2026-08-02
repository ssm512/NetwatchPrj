package com.ssm.netwatch.diagnosis.controller;

import com.ssm.netwatch.diagnosis.service.DiagnosisService;
import com.ssm.netwatch.website.domain.Website;
import com.ssm.netwatch.website.service.WebsiteService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 종합 진단 이력 조회 화면 요청을 처리하는 컨트롤러. (INC-05)
 *
 * <p>진단은 시스템이 자동 수행하므로 조회(GET)만 있다.
 * 기간, 진단 코드, 대상 웹사이트로 필터링할 수 있다.
 */
@Controller
@RequestMapping("/diagnoses")
@RequiredArgsConstructor
public class DiagnosisController {

    private final DiagnosisService diagnosisService;
    private final WebsiteService websiteService;

    /**
     * 종합 진단 이력 목록을 필터 조건에 따라 조회하여 화면에 표시한다.
     *
     * <p>[학습 포인트 - @RequestParam(required = false)]
     * 쿼리 파라미터가 없으면 null이 바인딩된다 — null 조건은 매퍼의
     * 동적 SQL에서 제외되므로 "필터 없음 = 전체 조회"가 자연스럽게 된다.
     * 날짜는 {@code @DateTimeFormat(iso = DATE)}로 yyyy-MM-dd 형식을 받는다
     * (HTML input type="date"의 제출 형식과 일치).
     * to 날짜는 "그날 포함" 의미이므로 다음 날 0시 미만(&lt;)으로 변환한다.
     *
     * @param websiteId     대상 웹사이트 ID (선택)
     * @param diagnosisCode 진단 코드 (선택)
     * @param from          조회 시작일 (선택)
     * @param to            조회 종료일 (선택, 해당 일 포함)
     * @param model         뷰에 전달할 모델
     * @return 진단 이력 목록 뷰 이름
     */
    @GetMapping
    public String list(@RequestParam(required = false) Long websiteId,
                       @RequestParam(required = false) String diagnosisCode,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                       Model model) {
        model.addAttribute("diagnoses", diagnosisService.findByFilter(
                websiteId,
                diagnosisCode,
                from != null ? from.atStartOfDay() : null,
                to != null ? to.plusDays(1).atStartOfDay() : null));

        // 필터 폼의 웹사이트 선택 목록과 이름 표시용 Map
        List<Website> websites = websiteService.findAll();
        Map<Long, Website> websitesById = new HashMap<>();
        for (Website website : websites) {
            websitesById.put(website.getWebsiteId(), website);
        }
        model.addAttribute("websites", websites);
        model.addAttribute("websitesById", websitesById);

        // 선택 상태 유지용 — 뷰에서 현재 필터 값을 다시 표시한다
        model.addAttribute("selectedWebsiteId", websiteId);
        model.addAttribute("selectedDiagnosisCode", diagnosisCode);
        model.addAttribute("selectedFrom", from);
        model.addAttribute("selectedTo", to);
        return "diagnosis/diagnosis-list";
    }
}
