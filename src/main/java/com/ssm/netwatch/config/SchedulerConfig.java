package com.ssm.netwatch.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 스케줄링 기능 활성화 설정.
 *
 * <p>[학습 포인트]
 * - {@code @EnableScheduling}: 스프링의 스케줄링 인프라를 켠다.
 *   이 어노테이션이 있어야 빈 안의 {@code @Scheduled} 메서드
 *   (예: PingService.pingAllDevices)가 주기적으로 실행된다.
 *   없으면 @Scheduled가 붙어 있어도 조용히 무시되므로 주의.
 * - 동작 원리: 애플리케이션 구동 시 스프링이 모든 빈을 훑어
 *   @Scheduled 메서드를 찾아 내부 스케줄러(TaskScheduler)에 등록한다.
 * - 기본 스케줄러는 스레드 1개로 동작한다. 따라서 @Scheduled 작업이
 *   여러 개면 순차 실행되며, 한 작업이 오래 걸리면 다른 작업이 밀린다.
 *   Phase 1은 Ping 작업 하나뿐이라 기본값으로 충분하다.
 * - 실행 주기 방식 비교: fixedDelay(이전 실행 "종료" 후 N ms 뒤 시작 —
 *   작업 시간이 들쭉날쭉해도 겹치지 않음), fixedRate(이전 실행 "시작" 기준),
 *   cron(달력 기반). PingService는 fixedDelay를 사용한다.
 */
@Configuration
@EnableScheduling
public class SchedulerConfig {
}
