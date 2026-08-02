package com.ssm.netwatch.config;

import com.ssm.netwatch.auth.service.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import java.io.IOException;

/**
 * Spring Security 설정. 인증/인가, 로그인/로그아웃, 세션 정책을 구성한다.
 *
 * <p>[학습 포인트 - Spring Security의 큰 그림]
 * Security는 서블릿 "필터 체인"으로 동작한다. 모든 HTTP 요청은 컨트롤러에
 * 도달하기 전에 일련의 보안 필터를 통과하며, 여기서 인증(Authentication:
 * 누구인지 확인)과 인가(Authorization: 권한이 있는지 확인)가 처리된다.
 * 이 클래스는 그 필터 체인의 동작 규칙을 정의한다.
 *
 * <p>- {@code @EnableWebSecurity}: Security 필터 체인 인프라를 활성화한다.
 * - {@code @RequiredArgsConstructor}: final 필드(customUserDetailsService)를
 *   생성자 주입으로 받는다.
 */
@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService customUserDetailsService;

    /**
     * HTTP 보안 필터 체인을 구성한다.
     *
     * <p>[학습 포인트]
     * - HttpSecurity는 빌더 패턴으로 설정을 쌓아가는 객체. 각 설정 메서드는
     *   람다(Customizer)를 받아 세부 옵션을 지정하고, 마지막에 build()로
     *   SecurityFilterChain을 완성한다.
     * - 인가 규칙은 "위에서부터 먼저 매칭"되므로 구체적인 규칙을 앞에,
     *   포괄 규칙(anyRequest)을 맨 뒤에 둔다.
     *
     * @param http HttpSecurity 빌더
     * @return 구성된 SecurityFilterChain
     * @throws Exception 설정 중 오류 발생 시
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // 로그인 페이지와 정적 리소스는 인증 없이 허용, 주요 기능 URL은 인증 필요
            // permitAll(): 누구나 접근 가능 / authenticated(): 로그인한 사용자만
            // "/**"는 하위 경로 전체를 의미하는 Ant 스타일 패턴
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/login", "/css/**", "/js/**", "/images/**").permitAll()
                .requestMatchers("/dashboard/**", "/devices/**", "/incidents/**", "/notifications/**",
                                 "/websites/**", "/diagnoses/**").authenticated()
                // anyRequest(): 위에서 매칭되지 않은 나머지 전부 — 기본값을 "인증 필요"로
                // 두는 화이트리스트 방식이 누락 실수에 안전하다
                .anyRequest().authenticated()
            )
            // 폼 로그인 - 성공/실패 시 커스텀 핸들러로 위임
            // loginPage("/login"): 기본 제공 로그인 페이지 대신 우리가 만든 페이지 사용.
            // POST /login 처리는 Security 필터가 자동으로 담당한다(컨트롤러 불필요)
            .formLogin(form -> form
                .loginPage("/login")
                .successHandler(authenticationSuccessHandler())
                .failureHandler(authenticationFailureHandler())
                .permitAll()
            )
            // 로그아웃 시 세션 무효화 및 세션 쿠키 삭제
            // 세션만 무효화해도 되지만 쿠키까지 지워야 브라우저에 흔적이 남지 않는다
            .logout(logout -> logout
                .logoutUrl("/logout")
                .logoutSuccessUrl("/login?logout")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
            )
            // 계정당 동시 세션 1개로 제한 — 새 로그인이 발생하면 기존 세션은 만료되고
            // 기존 브라우저는 다음 요청 시 /login?expired 로 이동한다
            .sessionManagement(session -> session
                .maximumSessions(1)
                .expiredUrl("/login?expired")
            )
            // CSRF 보호 기본값 사용: 폼 전송 시 서버가 발급한 토큰을 함께 보내야 한다.
            // Thymeleaf는 th:action 사용 시 hidden 필드로 토큰을 자동 삽입해 준다
            .csrf(Customizer.withDefaults());

        return http.build();
    }

    /**
     * 로그인 성공 시 처리 핸들러를 생성한다.
     *
     * <p>[학습 포인트]
     * - AuthenticationSuccessHandler는 메서드가 하나뿐인 함수형 인터페이스라서
     *   람다식으로 구현할 수 있다. (request, response, authentication) 세 파라미터를
     *   받는 onAuthenticationSuccess() 메서드를 람다 본문이 대신한다.
     * - authentication.getName(): 인증된 사용자의 username(= loginId)을 반환.
     * - 성공 시 할 일: ① 실패 횟수 초기화(연속 5회 잠금 정책이므로)
     *   ② 대시보드로 리다이렉트.
     *
     * @return 로그인 성공 핸들러
     */
    @Bean
    public AuthenticationSuccessHandler authenticationSuccessHandler() {
        return (HttpServletRequest request, HttpServletResponse response, Authentication authentication) -> {
            customUserDetailsService.handleLoginSuccess(authentication.getName());
            response.sendRedirect("/dashboard");
        };
    }

    /**
     * 로그인 실패 시 처리 핸들러를 생성한다. 계정 잠금 예외는 별도 처리하고,
     * 그 외의 경우 로그인 실패 횟수를 증가시킨다.
     *
     * <p>[학습 포인트]
     * - 실패 원인은 exception의 타입으로 구분한다:
     *   LockedException(계정 잠김), BadCredentialsException(비밀번호 오류) 등.
     * - 리다이렉트 URL의 쿼리 파라미터(?locked, ?error)는 로그인 페이지에서
     *   Thymeleaf의 param 접근(예: ${param.locked})으로 안내 문구를 분기하는 용도.
     *
     * @return 로그인 실패 핸들러
     */
    @Bean
    public AuthenticationFailureHandler authenticationFailureHandler() {
        return (HttpServletRequest request, HttpServletResponse response, AuthenticationException exception) -> {
            // 로그인 폼에서 전송된 ID 입력값. Security 기본 파라미터 이름이 "username"
            String loginId = request.getParameter("username");

            // 이미 잠긴 계정이면 실패 횟수를 더 늘리지 않고 잠금 안내로 리다이렉트
            // instanceof: 예외 객체의 실제 타입을 검사하는 연산자
            if (exception instanceof org.springframework.security.authentication.LockedException) {
                response.sendRedirect("/login?locked");
                return;
            }

            // 그 외 실패는 실패 횟수 증가 처리 (임계치 도달 시 CustomUserDetailsService에서 잠금 처리)
            // isBlank(): 빈 문자열 또는 공백만 있는 문자열인지 검사 (Java 11+)
            if (loginId != null && !loginId.isBlank()) {
                customUserDetailsService.handleLoginFailure(loginId);
            }
            response.sendRedirect("/login?error");
        };
    }

    /**
     * 비밀번호 암호화에 사용할 인코더를 생성한다.
     *
     * <p>[학습 포인트]
     * - BCrypt는 단방향 해시 알고리즘: 암호화는 가능하지만 복호화는 불가능하다.
     *   검증은 "입력값을 해시해서 저장된 해시와 비교"하는 matches()로 수행.
     * - 같은 비밀번호라도 매번 다른 해시가 생성된다(내부에 랜덤 salt 포함).
     *   그래서 해시값을 단순 문자열 비교(equals)하면 안 되고 matches()를 써야 한다.
     * - 의도적으로 느린 알고리즘이라 무차별 대입(brute force) 공격에 강하다.
     *
     * @return BCryptPasswordEncoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * DAO 기반 인증 제공자를 생성한다.
     *
     * <p>[학습 포인트]
     * - AuthenticationProvider는 실제 인증 로직을 수행하는 컴포넌트.
     *   DaoAuthenticationProvider는 그중 "DB에서 사용자를 조회해 비밀번호를
     *   비교하는" 가장 일반적인 구현체다.
     * - 동작 순서: UserDetailsService(생성자로 주입)로 사용자 조회
     *   → PasswordEncoder로 비밀번호 대조 → 계정 상태(잠금/비활성) 검사
     *   → 성공 시 Authentication 객체를 만들어 SecurityContext에 저장.
     * - 이 빈을 등록하면 Security가 자동으로 감지해 인증 과정에 사용한다.
     *
     * @return 구성된 AuthenticationProvider
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(customUserDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }
}
