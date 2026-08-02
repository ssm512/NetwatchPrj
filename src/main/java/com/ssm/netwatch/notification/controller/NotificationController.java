package com.ssm.netwatch.notification.controller;

import com.ssm.netwatch.notification.service.NotificationService;
import com.ssm.netwatch.notification.service.WebsiteNotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * 알림 이력 화면 요청을 처리하는 컨트롤러.
 *
 * <p>알림은 시스템이 자동 발송하고 사용자는 이력만 확인하므로
 * IncidentController와 마찬가지로 조회(GET) 기능만 있다.
 */
@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;
    private final WebsiteNotificationService websiteNotificationService;

    /**
     * 전체 알림 목록을 조회하여 화면에 표시한다.
     *
     * <p>GET /notifications 에 매핑. 발송 실패(FAIL) 건을 화면에서
     * 구분 표시하면 알림 누락을 쉽게 파악할 수 있다.
     *
     * @param model 뷰에 전달할 모델
     * @return 알림 목록 뷰 이름
     */
    @GetMapping
    public String list(Model model) {
        model.addAttribute("notifications", notificationService.findAll());
        model.addAttribute("websiteNotifications", websiteNotificationService.findAll());
        return "notification/notification-list";
    }
}
