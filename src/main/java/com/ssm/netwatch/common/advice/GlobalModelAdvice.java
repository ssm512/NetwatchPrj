package com.ssm.netwatch.common.advice;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * 모든 컨트롤러에 공통 모델 속성을 주입하는 어드바이스.
 * Thymeleaf 3.1에서 #request 사용이 제한되므로 currentUri를 모델로 전달한다.
 *
 * <p>[학습 포인트]
 * - Thymeleaf 3.1부터 템플릿에서 {@code #request} 같은 웹 객체 직접 접근이
 *   보안상 금지되었다. 템플릿에 필요한 값은 이렇게 컨트롤러/어드바이스에서
 *   모델에 담아 명시적으로 전달해야 한다.
 * - {@code @ControllerAdvice} 안의 {@code @ModelAttribute} 메서드는
 *   "모든 컨트롤러의 모든 요청" 처리 전에 실행되어 반환값을 모델에 넣는다.
 *   각 컨트롤러에서 반복 코드를 없애는 횡단 관심사(cross-cutting) 처리 방식.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    /**
     * 현재 요청 URI를 모든 뷰 모델에 추가한다.
     *
     * <p>[학습 포인트]
     * - {@code @ModelAttribute("currentUri")}: 반환값을 "currentUri"라는 이름으로
     *   모델에 등록한다. 모든 Thymeleaf 템플릿에서 ${currentUri}로 접근 가능.
     * - 주 용도: 사이드바/네비게이션에서 현재 페이지 메뉴를 활성(active) 표시.
     *   예: th:classappend="${#strings.startsWith(currentUri, '/devices')} ? 'active'"
     * - HttpServletRequest 파라미터는 스프링이 현재 요청 객체를 자동 주입한다.
     * - getRequestURI()는 쿼리스트링을 제외한 경로만 반환한다. (예: /devices/3/edit)
     *
     * @param request 현재 HTTP 요청
     * @return 현재 요청 URI
     */
    @ModelAttribute("currentUri")
    public String currentUri(HttpServletRequest request) {
        return request.getRequestURI();
    }
}
