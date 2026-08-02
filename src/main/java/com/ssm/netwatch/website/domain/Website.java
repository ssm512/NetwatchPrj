package com.ssm.netwatch.website.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * HTTP GET 모니터링 대상 웹사이트를 나타내는 도메인 클래스.
 *
 * <p>WEBSITES 테이블과 1:1 대응. Device와 같은 패턴 —
 * 현재 상태는 이 객체에, 개별 검사 이력은 HttpCheckLog에 쌓인다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Website {

    private Long websiteId;           // PK (BIGSERIAL 자동 증가)
    private String websiteName;       // 웹사이트 이름 (예: 사내 포털)
    private String url;               // HTTP GET 검사 대상 대표 URL
    private Long serverDeviceId;      // 호스팅 서버 장비 ID (단일 서버 의존 관계, 미연결 시 null)
    private int checkIntervalSeconds; // 검사 주기(초)
    private int timeoutMs;            // HTTP 응답 대기 한도(ms)
    private String status;            // UP, WARNING, DOWN, UNKNOWN — WARNING은 1~2회 연속 실패 상태
    private int failCount;            // 연속 HTTP 실패 횟수 (성공 시 0으로 초기화)
    private int successCount;         // 연속 HTTP 성공 횟수 (실패 시 0으로 초기화)
    private boolean enabled;          // 모니터링 대상 여부 — false면 검사 대상에서 제외
    private LocalDateTime createdAt;  // 등록 시각
    private LocalDateTime updatedAt;  // 마지막 수정 시각
}
