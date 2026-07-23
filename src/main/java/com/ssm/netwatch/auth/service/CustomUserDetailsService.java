package com.ssm.netwatch.auth.service;

import com.ssm.netwatch.auth.domain.CustomUserDetails;
import com.ssm.netwatch.auth.domain.User;
import com.ssm.netwatch.auth.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * Spring Security 인증을 위한 사용자 상세 서비스.
 * 로그인 성공/실패 처리 및 계정 잠금 로직을 담당한다.
 *
 * <p>[학습 포인트]
 * - {@link UserDetailsService}는 Security가 정의한 인터페이스로,
 *   "username으로 사용자 정보를 찾아오는 방법"을 우리가 구현해서 제공하는 확장 지점이다.
 *   DB 조회든 LDAP이든 상관없이 이 인터페이스만 구현하면 Security 인증에 연결된다.
 * - {@code @Service}: 비즈니스 로직 계층의 빈으로 등록. 기능상 @Component와 같지만
 *   계층 역할을 드러내는 의미가 있다.
 * - {@code @RequiredArgsConstructor}: final 필드(userMapper)를 받는 생성자를 자동 생성.
 *   Spring은 생성자가 하나뿐이면 @Autowired 없이도 자동으로 의존성을 주입한다
 *   (생성자 주입 방식 — 필드 주입보다 테스트가 쉽고 불변성이 보장되어 권장됨).
 */
@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    /** 계정 잠금 기준이 되는 연속 로그인 실패 횟수. 상수로 뽑아 의미를 명확히 한다. */
    private static final int MAX_LOGIN_FAIL_COUNT = 5;

    private final UserMapper userMapper;

    /**
     * 로그인 ID로 사용자를 조회하여 UserDetails로 반환한다.
     *
     * <p>[학습 포인트 - 호출 시점]
     * 사용자가 로그인 폼을 제출하면 DaoAuthenticationProvider가 이 메서드를 호출한다.
     * 여기서 반환한 UserDetails를 가지고 Provider가
     * ① 비밀번호 일치 검사(PasswordEncoder.matches)
     * ② 잠금/활성화/만료 상태 검사(isAccountNonLocked 등)를 수행한다.
     * 즉 이 메서드는 "조회"만 담당하고, 검증은 Security가 한다.
     *
     * <p>UsernameNotFoundException을 던지면 인증 실패로 처리된다.
     * (기본 설정에서는 보안상 BadCredentialsException으로 감춰져서
     * 사용자에게는 "ID 없음"과 "비밀번호 틀림"이 구분되지 않는다.)
     *
     * @param loginId 로그인 ID
     * @return 조회된 사용자의 UserDetails
     * @throws UsernameNotFoundException 사용자를 찾을 수 없는 경우
     */
    @Override
    public UserDetails loadUserByUsername(String loginId) throws UsernameNotFoundException {
        User user = userMapper.findByLoginId(loginId);

        // MyBatis는 조회 결과가 없으면 null을 반환하므로 직접 예외로 변환한다
        if (user == null) {
            throw new UsernameNotFoundException("사용자를 찾을 수 없습니다: " + loginId);
        }

        // User(도메인 객체)를 Security가 이해하는 UserDetails 규격으로 감싸서 반환
        return new CustomUserDetails(user);
    }

    /**
     * 로그인 실패를 처리한다. 실패 횟수를 증가시키고,
     * 최대 실패 횟수에 도달하면 계정을 잠근다.
     *
     * <p>SecurityConfig의 AuthenticationFailureHandler에서 호출된다.
     * 이미 잠긴 계정(LockedException)은 핸들러 쪽에서 걸러지므로
     * 여기 도달하는 것은 비밀번호 오류 등 일반 실패 케이스다.
     *
     * @param loginId 로그인 ID
     */
    public void handleLoginFailure(String loginId) {
        // DB에서 직접 +1 (UPDATE ... SET count = count + 1) — 동시 요청에도 안전
        userMapper.incrementLoginFailCount(loginId);

        // 갱신된 실패 횟수를 다시 조회하여 임계치(5회) 도달 시 계정 잠금
        // null 체크: 존재하지 않는 ID로 로그인 시도한 경우 user가 null일 수 있다
        User user = userMapper.findByLoginId(loginId);
        if (user != null && user.getLoginFailCount() >= MAX_LOGIN_FAIL_COUNT) {
            userMapper.lockAccount(loginId);
        }
    }

    /**
     * 로그인 성공을 처리한다. 로그인 실패 횟수를 초기화한다.
     *
     * <p>SecurityConfig의 AuthenticationSuccessHandler에서 호출된다.
     * "연속 5회 실패 시 잠금" 정책이므로 성공하면 카운트를 0으로 되돌려야 한다.
     *
     * @param loginId 로그인 ID
     */
    public void handleLoginSuccess(String loginId) {
        userMapper.resetLoginFailCount(loginId);
    }
}
