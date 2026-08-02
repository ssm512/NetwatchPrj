package com.ssm.netwatch.website.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * HTTP GET 검사 1회의 결과를 나타내는 도메인 클래스.
 *
 * <p>HTTP_CHECK_LOGS 테이블과 1:1 대응. PingLog와 같은 append-only 이력.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class HttpCheckLog {

    private Long httpCheckLogId;     // PK (BIGSERIAL 자동 증가)
    private Long websiteId;          // 검사 대상 웹사이트 ID
    private boolean success;         // 검사 성공 여부
    private Integer statusCode;      // HTTP 상태 코드 (연결 실패 시 null)
    private Integer responseTimeMs;  // 응답 시간(ms) — 요청 시작부터 응답 완료까지
    private String errorType;        // 오류 유형: TIMEOUT, CONNECT_FAIL, DNS_FAIL, SSL_ERROR, HTTP_ERROR 등
    private String errorMessage;     // 오류 상세 메시지
    private LocalDateTime checkedAt; // 검사 시각
}
