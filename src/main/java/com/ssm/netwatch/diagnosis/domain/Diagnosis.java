package com.ssm.netwatch.diagnosis.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 종합 장애 진단 1회의 결과를 나타내는 도메인 클래스. (DIAG-07)
 *
 * <p>DIAGNOSES 테이블과 1:1 대응. 진단 시점의 웹사이트/서버/네트워크 장비
 * 상태 조합을 스냅샷으로 보존해, 개별 상태가 이후 바뀌어도 판단 근거가 남는다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Diagnosis {

    private Long diagnosisId;         // PK (BIGSERIAL 자동 증가)
    private Long websiteId;           // 진단 대상 웹사이트 ID
    private Long websiteIncidentId;   // 관련 웹사이트 장애 ID (없으면 null)
    private String overallStatus;     // 종합 상태: UP, DEGRADED, DOWN
    private String diagnosisCode;     // 진단 코드: NETWORK_FAILURE_SUSPECTED 등 6종
    private String websiteStatus;     // 진단 시점 웹사이트 상태 (판단 근거)
    private String serverStatus;      // 진단 시점 서버 상태 (미연결 시 UNKNOWN)
    private String networkStatus;     // 진단 시점 상위 네트워크 장비 상태 (미연결 시 UNKNOWN)
    private String probableCause;     // 추정 원인
    private String recommendedAction; // 권장 조치
    private LocalDateTime diagnosedAt; // 진단 시각
}
