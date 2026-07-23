package com.ssm.netwatch.auth.controller;

import com.ssm.netwatch.auth.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * 관리자 계정 추가 등록 화면 요청을 처리하는 컨트롤러.
 *
 * <p>로그인한 관리자가 다른 관리자 계정을 추가로 등록하는 용도이며,
 * 공개 회원가입은 아니다. SecurityConfig의 anyRequest().authenticated()에
 * 의해 이 경로도 로그인한 사용자만 접근할 수 있다.
 */
@Controller
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    /**
     * 관리자 등록 폼 화면을 표시한다.
     *
     * @return 관리자 등록 폼 뷰 이름
     */
    @GetMapping("/new")
    public String newForm() {
        return "auth/user-form";
    }

    /**
     * 새 관리자 계정을 등록한다.
     *
     * <p>검증 순서: 비밀번호 확인 일치 → 비밀번호 형식 → 아이디 중복.
     * 실패 시 PRG 패턴으로 폼에 되돌아가며 쿼리 파라미터로 에러 종류를 전달한다.
     *
     * @param loginId         로그인 ID
     * @param password        비밀번호
     * @param passwordConfirm 비밀번호 확인
     * @param userName        사용자 이름
     * @return 성공 시 대시보드로, 실패 시 등록 폼으로 리다이렉트
     */
    @PostMapping("/new")
    public String register(@RequestParam String loginId,
                            @RequestParam String password,
                            @RequestParam String passwordConfirm,
                            @RequestParam String userName) {
        if (!password.equals(passwordConfirm)) {
            return "redirect:/users/new?mismatch";
        }
        if (!userService.isValidPassword(password)) {
            return "redirect:/users/new?invalid";
        }
        if (userService.existsByLoginId(loginId)) {
            return "redirect:/users/new?duplicate";
        }

        userService.register(loginId, password, userName);
        return "redirect:/dashboard";
    }
}
