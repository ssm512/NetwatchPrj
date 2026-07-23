package com.ssm.netwatch.auth.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * User 엔티티를 Spring Security의 UserDetails로 어댑팅하는 클래스.
 *
 * <p>[학습 포인트 - 왜 이 클래스가 필요한가]
 * Spring Security는 인증 과정에서 사용자 정보를 {@link UserDetails} 인터페이스로만 다룬다.
 * 우리 프로젝트의 User 클래스를 Security가 직접 알 수 없으므로,
 * User를 감싸서(wrapping) UserDetails 규격에 맞춰주는 "어댑터"가 이 클래스다.
 * (디자인 패턴 중 어댑터 패턴에 해당)
 *
 * <p>인증 흐름: 로그인 시도 → CustomUserDetailsService.loadUserByUsername()이
 * DB에서 User 조회 → CustomUserDetails로 감싸 반환 → Security가 아래 메서드들을
 * 호출해 비밀번호 일치, 잠금 여부, 활성화 여부를 순서대로 검사한다.
 *
 * <p>[학습 포인트 - Lombok]
 * - {@code @RequiredArgsConstructor}: final 필드(user)를 파라미터로 받는 생성자를 생성.
 *   즉 new CustomUserDetails(user) 형태로만 만들 수 있다.
 * - {@code @Getter}: getUser() 생성. 로그인 후 컨트롤러에서 원본 User 정보에
 *   접근할 때 사용할 수 있다.
 */
@Getter
@RequiredArgsConstructor
public class CustomUserDetails implements UserDetails {

    private final User user;

    /**
     * 사용자의 권한 목록을 반환한다.
     *
     * <p>[학습 포인트]
     * - Security 관례상 역할(role)에는 "ROLE_" 접두사를 붙인다.
     *   hasRole("ADMIN") 검사 시 내부적으로 "ROLE_ADMIN" 권한을 찾기 때문.
     * - 반환 타입 {@code Collection<? extends GrantedAuthority>}:
     *   "GrantedAuthority 또는 그 하위 타입의 컬렉션"이라는 뜻(제네릭 와일드카드).
     *   여기서는 구현체인 SimpleGrantedAuthority를 담아 반환한다.
     * - List.of(...)는 불변(immutable) 리스트를 만드는 Java 9+ 팩토리 메서드.
     *
     * @return "ROLE_" 접두사가 붙은 권한 목록
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole()));
    }

    /**
     * 사용자의 비밀번호(암호화된 값)를 반환한다.
     *
     * <p>Security의 DaoAuthenticationProvider가 이 값과 사용자가 입력한 비밀번호를
     * PasswordEncoder.matches()로 비교한다. BCrypt는 단방향 해시라서
     * 복호화가 아니라 "입력값을 같은 방식으로 해시해서 비교"하는 방식이다.
     *
     * @return 비밀번호
     */
    @Override
    public String getPassword() {
        return user.getPassword();
    }

    /**
     * 사용자의 로그인 ID를 반환한다.
     *
     * <p>Security에서 말하는 "username"은 화면 표시용 이름이 아니라
     * 인증에 사용하는 고유 식별자를 의미한다. 우리 시스템에서는 loginId가 그 역할.
     *
     * @return 로그인 ID
     */
    @Override
    public String getUsername() {
        return user.getLoginId();
    }

    /**
     * 계정 만료 여부를 반환한다.
     *
     * <p>메서드 이름이 "NonExpired"(만료되지 않음)이므로 true = 정상, false = 만료.
     * false를 반환하면 AccountExpiredException이 발생한다.
     * 이 프로젝트는 계정 만료 정책을 사용하지 않으므로 항상 true.
     *
     * @return 항상 true (만료 기능 미사용)
     */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    /**
     * 계정 잠금 여부를 반환한다.
     *
     * <p>User.accountLocked가 true(잠김)면 이 메서드는 false(잠기지 않음이 아님)를
     * 반환해야 하므로 부정 연산자(!)로 뒤집는다.
     * false 반환 시 Security가 LockedException을 던지고,
     * SecurityConfig의 실패 핸들러가 /login?locked 로 리다이렉트한다.
     *
     * @return 계정이 잠겨있지 않으면 true
     */
    @Override
    public boolean isAccountNonLocked() {
        return !user.isAccountLocked();
    }

    /**
     * 자격 증명(비밀번호) 만료 여부를 반환한다.
     *
     * <p>"90일마다 비밀번호 변경" 같은 정책에 쓰이는 항목.
     * false 반환 시 CredentialsExpiredException 발생. 이 프로젝트는 미사용.
     *
     * @return 항상 true (만료 기능 미사용)
     */
    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    /**
     * 계정 활성화 여부를 반환한다.
     *
     * <p>false 반환 시 DisabledException이 발생하며 로그인이 거부된다.
     * 탈퇴 처리된 계정을 삭제하지 않고 비활성화만 하는 용도로 활용할 수 있다.
     *
     * @return 활성화 상태이면 true
     */
    @Override
    public boolean isEnabled() {
        return user.isEnabled();
    }
}
