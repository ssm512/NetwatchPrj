package com.ssm.netwatch.monitoring.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 장비별 Ping 점검 결과 이력을 나타내는 도메인 클래스.
 *
 * <p>PING_LOGS 테이블과 1:1 대응. 점검 1회당 1행이 INSERT만 되고
 * 수정되지 않는 이력(append-only) 데이터다. 30초 주기 점검 기준
 * 장비당 하루 약 2,880건이 쌓이므로 Phase 2에서 보관 주기/파티셔닝을 고려할 수 있다.
 *
 * <p>[학습 포인트 - Integer vs int]
 * responseTimeMs를 int가 아닌 Integer(래퍼 타입)로 선언한 이유:
 * 기본형 int는 null을 가질 수 없지만, "실패해서 응답 시간이 없음"을
 * 표현하려면 null이 필요하다. DB의 NULL 컬럼과 매핑되는 필드는
 * 래퍼 타입을 쓰는 것이 안전하다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PingLog {

    private Long pingLogId;          // PK (BIGSERIAL 자동 증가)
    private Long deviceId;           // FK → DEVICES.device_id (어느 장비의 점검 결과인지)
    private boolean success;         // Ping 점검 성공 여부
    private Integer responseTimeMs;  // 응답 시간(ms), 실패 시 null
    private LocalDateTime checkedAt; // 점검 시각
    private String errorMessage;     // 실패 시 오류 메시지, 성공 시 null
}
