package com.ssm.netwatch.auth.service;

import com.ssm.netwatch.auth.domain.CustomUserDetails;
import com.ssm.netwatch.auth.domain.User;
import com.ssm.netwatch.auth.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private static final int MAX_LOGIN_FAIL_COUNT = 5;

    private final UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String loginId) throws UsernameNotFoundException {
        User user = userMapper.findByLoginId(loginId);

        if (user == null) {
            throw new UsernameNotFoundException("사용자를 찾을 수 없습니다: " + loginId);
        }

        return new CustomUserDetails(user);
    }

    public void handleLoginFailure(String loginId) {
        userMapper.incrementLoginFailCount(loginId);

        User user = userMapper.findByLoginId(loginId);
        if (user != null && user.getLoginFailCount() >= MAX_LOGIN_FAIL_COUNT) {
            userMapper.lockAccount(loginId);
        }
    }

    public void handleLoginSuccess(String loginId) {
        userMapper.resetLoginFailCount(loginId);
    }
}
