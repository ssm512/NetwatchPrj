package com.ssm.netwatch.common.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * 애플리케이션 전역 예외를 처리하는 핸들러.
 *
 * <p>[학습 포인트]
 * - {@code @ControllerAdvice}: 모든 컨트롤러에 공통으로 적용되는 부가 기능
 *   (예외 처리, 모델 속성 등)을 한곳에 모으는 어노테이션.
 *   각 컨트롤러마다 try-catch를 쓰는 대신 여기서 일괄 처리한다(관심사 분리).
 * - {@code @ExceptionHandler(X.class)}: 컨트롤러 처리 중 X 예외가 던져지면
 *   이 메서드가 대신 호출된다. 더 구체적인 타입의 핸들러가 우선 매칭되므로
 *   AccessDeniedException은 전용 핸들러로, 나머지는 Exception 핸들러로 간다.
 * - {@code @ResponseStatus}: 응답 HTTP 상태 코드를 지정한다.
 *   지정하지 않으면 뷰를 정상 반환했으므로 200이 나가버린다.
 * - {@code @Slf4j}(Lombok): {@code private static final Logger log = ...}
 *   선언을 자동 생성해 log.warn(), log.error()를 바로 쓸 수 있게 한다.
 */
@Slf4j
@ControllerAdvice
public class GlobalExceptionHandler {

    /**
     * 접근 권한 거부 예외를 처리한다.
     *
     * <p>인증은 됐지만 권한이 부족한 경우(403 Forbidden).
     * 예: USER 권한 사용자가 ADMIN 전용 URL에 접근했을 때
     * Spring Security가 AccessDeniedException을 던진다.
     * 참고로 "인증 자체가 안 된" 경우(401)는 Security 필터 단계에서
     * 로그인 페이지로 리다이렉트되므로 여기까지 오지 않는다.
     *
     * @param e     발생한 예외
     * @param model 에러 페이지에 전달할 모델
     * @return 에러 뷰 이름
     */
    @ExceptionHandler(AccessDeniedException.class)
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String handleAccessDenied(AccessDeniedException e, Model model) {
        // 권한 문제는 장애가 아니므로 warn 레벨로 기록 (error는 관제 대상)
        log.warn("접근 거부: {}", e.getMessage());
        // Model: 뷰(Thymeleaf)에 데이터를 전달하는 객체. ${status}, ${message}로 참조
        model.addAttribute("status", 403);
        model.addAttribute("message", "접근 권한이 없습니다.");
        // templates/error/error.html 을 공용 에러 페이지로 사용
        return "error/error";
    }

    /**
     * 존재하지 않는 리소스 요청 예외를 처리한다.
     *
     * <p>매핑되지 않은 URL이나 없는 정적 파일을 요청하면(404)
     * Spring Boot 3.2+ 기준 NoResourceFoundException이 발생한다.
     * 이를 잡아 화이트라벨 에러 페이지 대신 우리 에러 페이지를 보여준다.
     *
     * @param e     발생한 예외
     * @param model 에러 페이지에 전달할 모델
     * @return 에러 뷰 이름
     */
    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(NoResourceFoundException e, Model model) {
        log.warn("리소스 없음: {}", e.getMessage());
        model.addAttribute("status", 404);
        model.addAttribute("message", "요청하신 페이지를 찾을 수 없습니다.");
        return "error/error";
    }

    /**
     * 그 외 처리되지 않은 모든 예외를 처리한다.
     *
     * <p>Exception은 모든 예외의 최상위 타입이므로 마지막 안전망 역할.
     * 예상 못 한 오류(NPE, DB 연결 실패 등)가 사용자에게
     * 스택트레이스로 노출되는 것을 막고 일반적인 안내 문구만 보여준다.
     *
     * @param e     발생한 예외
     * @param model 에러 페이지에 전달할 모델
     * @return 에러 뷰 이름
     */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String handleException(Exception e, Model model) {
        // 세 번째 인자로 예외 객체를 넘기면 스택트레이스까지 로그에 남는다
        // (메시지 포맷의 {} 와 별개로, 마지막 Throwable 인자는 특별 취급됨)
        log.error("서버 오류: {}", e.getMessage(), e);
        model.addAttribute("status", 500);
        model.addAttribute("message", "서버 내부 오류가 발생했습니다. 잠시 후 다시 시도해 주세요.");
        return "error/error";
    }
}
