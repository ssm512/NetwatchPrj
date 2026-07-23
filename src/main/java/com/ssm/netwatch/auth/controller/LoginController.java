package com.ssm.netwatch.auth.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 로그인 화면 요청을 처리하는 컨트롤러.
 *
 * <p>[학습 포인트]
 * - {@code @Controller}: 이 클래스를 Spring MVC의 컨트롤러 빈으로 등록한다.
 *   {@code @RestController}와 달리 메서드의 반환값(String)을 JSON 응답이 아니라
 *   "뷰 이름"으로 해석한다. 즉 Thymeleaf 템플릿 파일을 찾아 렌더링한다.
 * - 로그인 "처리"(ID/비밀번호 검증)는 이 컨트롤러가 하지 않는다.
 *   POST /login 요청은 Spring Security의 필터(UsernamePasswordAuthenticationFilter)가
 *   가로채서 처리하므로, 컨트롤러에는 로그인 화면을 보여주는 GET 메서드만 있으면 된다.
 */
@Controller
public class LoginController {

    /**
     * 로그인 페이지를 반환한다.
     *
     * <p>[학습 포인트]
     * - {@code @GetMapping("/login")}: HTTP GET /login 요청을 이 메서드에 매핑한다.
     *   {@code @RequestMapping(value = "/login", method = RequestMethod.GET)}의 축약형.
     * - 반환값 "auth/login"은 뷰 리졸버(ViewResolver)에 의해
     *   src/main/resources/templates/auth/login.html 로 변환된다.
     *   (Thymeleaf 기본 설정: prefix = templates/, suffix = .html)
     * - SecurityConfig의 formLogin().loginPage("/login") 설정과 짝을 이룬다.
     *   미인증 사용자가 보호된 URL에 접근하면 Security가 이 경로로 리다이렉트한다.
     *
     * @return 로그인 뷰 이름
     */
    @GetMapping("/login")
    public String loginPage() {
        return "auth/login";
    }
}
