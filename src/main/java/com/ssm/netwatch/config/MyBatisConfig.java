package com.ssm.netwatch.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

/**
 * MyBatis 매퍼 스캔 설정.
 *
 * <p>[학습 포인트]
 * - {@code @Configuration}: 이 클래스가 스프링 설정 클래스임을 나타낸다.
 *   내부에 @Bean 메서드가 없어도, 클래스에 붙은 어노테이션(@MapperScan)을
 *   통해 설정을 적용하는 용도로 쓸 수 있다.
 * - {@code @MapperScan("com.ssm.netwatch.*.mapper")}: 지정한 패키지에서
 *   @Mapper 인터페이스를 찾아 구현 프록시를 만들고 빈으로 등록한다.
 *   중간의 {@code *}는 한 단계 패키지 와일드카드 — auth.mapper, monitoring.mapper,
 *   incident.mapper, notification.mapper 처럼 feature-first 구조에서
 *   각 기능 패키지 아래의 mapper 패키지를 모두 스캔한다.
 * - 사실 mybatis-spring-boot-starter는 @Mapper가 붙은 인터페이스를 자동 스캔하므로
 *   @MapperScan이 없어도 동작하지만, 스캔 범위를 명시해 두면
 *   구조 의도가 드러나고 스캔 대상을 통제할 수 있다.
 * - 매퍼 XML 위치(mapper/*.xml)나 카멜케이스 매핑 같은 나머지 MyBatis 설정은
 *   application.yaml의 mybatis.* 항목에서 관리한다.
 */
@Configuration
@MapperScan("com.ssm.netwatch.*.mapper")
public class MyBatisConfig {
}
