package com.ssm.netwatch.auth.service;

import com.ssm.netwatch.auth.domain.User;
import com.ssm.netwatch.auth.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.regex.Pattern;

/**
 * 관리자 계정 추가 등록을 담당하는 서비스.
 *
 * <p>로그인 처리를 맡는 {@link CustomUserDetailsService}와는 관심사가 달라
 * 별도 클래스로 분리했다. 이 서비스는 신규 계정 생성(아이디 중복 체크,
 * 비밀번호 형식 검증, BCrypt 인코딩, INSERT)만 담당한다.
 */
@Service
@RequiredArgsConstructor
public class UserService {

    /** 비밀번호 규칙: 영문과 숫자를 포함해 4자 이상. */
    private static final Pattern PASSWORD_PATTERN =
            Pattern.compile("^(?=.*[A-Za-z])(?=.*\\d)[A-Za-z\\d]{4,}$");

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    /**
     * 로그인 ID가 이미 사용 중인지 확인한다.
     *
     * @param loginId 확인할 로그인 ID
     * @return 이미 존재하면 true
     */
    public boolean existsByLoginId(String loginId) {
        return userMapper.findByLoginId(loginId) != null;
    }

    /**
     * 비밀번호가 형식 규칙(영문+숫자 포함, 4자 이상)을 만족하는지 확인한다.
     *
     * @param password 확인할 비밀번호
     * @return 규칙을 만족하면 true
     */
    public boolean isValidPassword(String password) {
        return PASSWORD_PATTERN.matcher(password).matches();
    }

    /**
     * 새 관리자 계정을 등록한다.
     *
     * <p>role은 "ADMIN"으로 고정한다(USERS.role CHECK 제약과 동일).
     * enabled, login_fail_count, account_locked는 DB 컬럼 DEFAULT로 처리된다.
     *
     * @param loginId    로그인 ID
     * @param rawPassword 평문 비밀번호 (BCrypt로 인코딩 후 저장)
     * @param userName   사용자 이름
     */
    public void register(String loginId, String rawPassword, String userName) {
        User user = User.builder()
                .loginId(loginId)
                .password(passwordEncoder.encode(rawPassword))
                .userName(userName)
                .role("ADMIN")
                .build();
        userMapper.insert(user);
    }
}
