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

/**
 * 장비 등록/조회/수정/삭제 화면 요청을 처리하는 컨트롤러.
 *
 * <p>[학습 포인트]
 * - 클래스의 {@code @RequestMapping("/devices")}: 이 컨트롤러의 모든 메서드
 *   URL 앞에 /devices 가 공통으로 붙는다. 메서드의 @GetMapping("/new")는
 *   실제로 GET /devices/new 를 의미한다.
 * - REST가 아닌 SSR(서버 사이드 렌더링) 방식이므로 폼 제출은 POST,
 *   화면 조회는 GET만 사용한다(HTML form은 PUT/DELETE를 지원하지 않음).
 * - 등록/수정을 모달이 아닌 별도 페이지로 만든 것은 Thymeleaf SSR과의
 *   호환성을 위한 설계 결정.
 */
@Controller
@RequestMapping("/devices")
@RequiredArgsConstructor
public class DeviceController {

    private final DeviceService deviceService;

    /**
     * 전체 장비 목록을 조회하여 화면에 표시한다.
     *
     * <p>{@code @GetMapping}에 경로가 없으면 클래스 레벨 경로 그대로
     * GET /devices 에 매핑된다.
     *
     * @param model 뷰에 전달할 모델
     * @return 장비 목록 뷰 이름
     */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("devices", deviceService.findAll());
        return "monitoring/device-list";
    }

    /**
     * 장비 등록 폼 화면을 표시한다.
     *
     * <p>빈 Device 객체를 모델에 담는 이유: Thymeleaf의 th:object="${device}"가
     * 폼과 객체를 바인딩하려면 (비어 있더라도) 객체가 모델에 존재해야 한다.
     * 등록/수정 폼(device-form)을 공유하므로, 수정 시에는 조회된 객체가 대신 담긴다.
     *
     * @param model 뷰에 전달할 모델
     * @return 장비 등록 폼 뷰 이름
     */
    @GetMapping("/new")
    public String newForm(Model model) {
        model.addAttribute("device", new Device());
        // 서버의 상위 네트워크 장비 선택 목록 (WEB-06)
        model.addAttribute("networkDevices", deviceService.findNetworkDevices());
        return "monitoring/device-form";
    }

    /**
     * 새 장비를 등록한다.
     *
     * <p>[학습 포인트]
     * - {@code @ModelAttribute}: 폼에서 전송된 파라미터(deviceName, ipAddress...)를
     *   이름이 일치하는 Device의 필드에 자동 바인딩한다(setter 사용).
     * - "redirect:" 접두사: 뷰 렌더링 대신 HTTP 302 리다이렉트 응답을 보낸다.
     *   PRG(Post-Redirect-Get) 패턴 — POST 후 리다이렉트하지 않으면
     *   새로고침 시 폼이 중복 제출되는 문제가 생긴다.
     *
     * @param device 등록할 장비 정보
     * @return 장비 목록으로 리다이렉트
     */
    @PostMapping("/new")
    public String register(@ModelAttribute Device device) {
        deviceService.register(device);
        return "redirect:/devices";
    }

    /**
     * 장비 수정 폼 화면을 표시한다.
     *
     * <p>{@code @PathVariable}: URL 경로의 {deviceId} 부분을 파라미터로 추출한다.
     * 예: GET /devices/3/edit → deviceId = 3.
     * 파라미터 이름과 경로 변수 이름이 같으면 이름 지정을 생략할 수 있다.
     *
     * @param deviceId 수정할 장비 ID
     * @param model    뷰에 전달할 모델
     * @return 장비 수정 폼 뷰 이름
     */
    @GetMapping("/{deviceId}/edit")
    public String editForm(@PathVariable Long deviceId, Model model) {
        model.addAttribute("device", deviceService.findById(deviceId));
        // 서버의 상위 네트워크 장비 선택 목록 (WEB-06)
        model.addAttribute("networkDevices", deviceService.findNetworkDevices());
        return "monitoring/device-form";
    }

    /**
     * 장비 정보를 수정한다.
     *
     * <p>deviceId를 폼 데이터가 아닌 URL 경로에서 받아 명시적으로 세팅하는 이유:
     * 폼의 hidden 필드에 의존하면 사용자가 값을 조작할 수 있으므로,
     * URL 경로의 ID를 신뢰 기준으로 삼는다.
     *
     * @param deviceId 수정할 장비 ID
     * @param device   수정할 장비 정보
     * @return 장비 목록으로 리다이렉트
     */
    @PostMapping("/{deviceId}/edit")
    public String update(@PathVariable Long deviceId, @ModelAttribute Device device) {
        device.setDeviceId(deviceId);
        deviceService.update(device);
        return "redirect:/devices";
    }

    /**
     * 장비를 삭제한다.
     *
     * <p>GET이 아닌 POST로 받는 이유: 삭제 같은 상태 변경 작업이 GET이면
     * 링크 클릭/크롤러 접근만으로 데이터가 삭제될 수 있고,
     * CSRF 보호도 POST 계열에만 적용되기 때문이다.
     *
     * @param deviceId 삭제할 장비 ID
     * @return 장비 목록으로 리다이렉트
     */
    @PostMapping("/{deviceId}/delete")
    public String delete(@PathVariable Long deviceId) {
        deviceService.delete(deviceId);
        return "redirect:/devices";
    }
}
