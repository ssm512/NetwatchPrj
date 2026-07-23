package com.ssm.netwatch;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * NetWatch 애플리케이션의 진입점.
 *
 * <p>[학습 포인트]
 * {@code @SpringBootApplication}은 세 어노테이션의 묶음이다:
 * - {@code @SpringBootConfiguration}: 이 클래스를 설정 클래스로 지정 (@Configuration의 특수형)
 * - {@code @EnableAutoConfiguration}: 클래스패스의 의존성을 보고 필요한 빈을 자동 구성.
 *   예: mybatis-spring-boot-starter가 있으면 SqlSessionFactory를,
 *   spring-boot-starter-web이 있으면 내장 톰캣과 DispatcherServlet을 자동 등록
 * - {@code @ComponentScan}: 이 클래스가 속한 패키지(com.ssm.netwatch) 이하에서
 *   @Component, @Service, @Controller, @Configuration 등을 스캔해 빈으로 등록.
 *   그래서 이 클래스는 반드시 최상위 패키지에 위치해야 하위 feature 패키지
 *   (auth, monitoring, incident, notification)가 모두 스캔 범위에 들어간다.
 */
@SpringBootApplication
public class NetwatchApplication {

	/**
	 * 스프링 부트 애플리케이션을 실행한다.
	 *
	 * <p>SpringApplication.run()이 하는 일: ApplicationContext(스프링 컨테이너) 생성
	 * → 컴포넌트 스캔 및 빈 등록/의존성 주입 → 자동 구성 적용
	 * → 내장 웹 서버(톰캣) 기동 → @Scheduled 등 라이프사이클 시작.
	 *
	 * @param args 커맨드라인 인자 (예: --server.port=8081 처럼 설정 재정의 가능)
	 */
	public static void main(String[] args) {
		SpringApplication.run(NetwatchApplication.class, args);
	}

}
