package com.ssm.netwatch.notification.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Slf4j
@Component
public class KakaoTalkClient {

    private static final String KAKAO_API_URL = "https://kapi.kakao.com/v2/api/talk/memo/default/send";

    @Value("${netwatch.notification.kakao.access-token}")
    private String accessToken;

    private final RestClient restClient = RestClient.create();

    /**
     * 카카오톡 나에게 보내기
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
            log.error("카카오톡 전송 실패: {}", e.getMessage());
            return false;
        }
    }

    private String buildTextTemplate(String message) {
        return "{\"object_type\":\"text\",\"text\":\"" + escapeJson(message) + "\",\"link\":{}}";
    }

    private String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n");
    }
}
