package com.ssm.netwatch.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 카카오톡 "나에게 보내기" API를 호출하는 클라이언트.
 *
 * <p>[학습 포인트]
 * - {@code @Component}: 특정 계층(@Service, @Controller 등)에 속하지 않는
 *   범용 빈 등록 어노테이션. 외부 API 클라이언트는 보통 @Component를 쓴다.
 * - {@code @Value("${...}")}: application.yaml의 설정값을 필드에 주입한다.
 *   액세스 토큰 같은 비밀값은 코드에 하드코딩하지 않고 설정/환경변수로
 *   분리하는 것이 원칙 (yaml도 git에 올리지 않거나 환경변수 참조로 관리).
 * - RestClient: Spring 6.1+에서 추가된 동기 HTTP 클라이언트.
 *   RestTemplate의 후속으로, 체이닝 방식의 읽기 쉬운 API를 제공한다.
 */
@Slf4j
@Component
public class KakaoTalkClient {

    /** 카카오 "나에게 보내기" REST API 엔드포인트 */
    private static final String KAKAO_API_URL = "https://kapi.kakao.com/v2/api/talk/memo/default/send";

    @Value("${netwatch.notification.kakao.access-token}")
    private String accessToken;

    private final RestClient restClient = RestClient.create();

    /**
     * 카카오톡 나에게 보내기
     *
     * <p>[학습 포인트 - 호출 체인]
     * post() → uri() → header() → contentType() → body() → retrieve()
     * 순으로 요청을 조립하고, retrieve()가 실제 HTTP 요청을 실행한다.
     * - Authorization 헤더: "Bearer {토큰}" 형식의 OAuth 2.0 인증.
     * - Content-Type이 JSON이 아니라 form-urlencoded인 것은 카카오 API 규격 —
     *   template_object라는 폼 파라미터 "값"에 JSON 문자열을 담는 구조다.
     * - toBodilessEntity(): 응답 본문은 버리고 상태 코드만 확인.
     *   4xx/5xx 응답이면 예외가 던져져 catch로 넘어간다.
     *
     * <p>예외를 밖으로 던지지 않고 boolean으로 변환하는 이유:
     * 호출자(NotificationService)는 "성공/실패"만 알면 재시도 정책을
     * 수행할 수 있으므로, 예외 처리를 이 클래스 안에서 끝낸다.
     *
     * @return 전송 성공 여부
     */
    public boolean send(String message) {
        try {
            String templateObject = buildTextTemplate(message);

            restClient.post()
                    .uri(KAKAO_API_URL)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body("template_object=" + templateObject)
                    .retrieve()
                    .toBodilessEntity();

            return true;
        } catch (Exception e) {
            // 네트워크 오류, 토큰 만료(401), 카카오 서버 오류 등 모든 실패를 false로 통일
            log.error("카카오톡 전송 실패: {}", e.getMessage());
            return false;
        }
    }

    /**
     * 카카오톡 텍스트 템플릿 JSON 문자열을 생성한다.
     *
     * <p>카카오 규격: {"object_type":"text","text":"내용","link":{}}
     * link는 필수 항목이라 빈 객체({})라도 넣어야 한다.
     * 라이브러리(Jackson) 없이 문자열로 직접 조립하므로
     * 메시지 내용의 특수문자 이스케이프가 반드시 필요하다.
     *
     * @param message 전송할 메시지
     * @return template_object 파라미터에 담을 JSON 문자열
     */
    private String buildTextTemplate(String message) {
        return "{\"object_type\":\"text\",\"text\":\"" + escapeJson(message) + "\",\"link\":{}}";
    }

    /**
     * JSON 문자열에 포함될 수 없는 특수 문자를 이스케이프 처리한다.
     *
     * <p>처리 순서가 중요하다: 역슬래시(\)를 가장 먼저 치환해야 한다.
     * 나중에 치환하면 앞서 추가한 이스케이프(\" 등)의 역슬래시까지
     * 다시 치환되어 JSON이 깨진다.
     *
     * @param text 원본 텍스트
     * @return 이스케이프 처리된 텍스트
     */
    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n");
    }
}
