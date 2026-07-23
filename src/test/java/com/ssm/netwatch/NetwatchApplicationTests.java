package com.ssm.netwatch;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * 스프링 애플리케이션 컨텍스트 로딩을 검증하는 기본 테스트.
 *
 * <p>[학습 포인트]
 * - {@code @SpringBootTest}: 실제 애플리케이션과 동일하게 전체 스프링 컨텍스트를
 *   띄워서 테스트한다. 빈 등록, 의존성 주입, 설정 파일 로딩까지 전부 수행되므로
 *   느리지만 "구성 자체가 깨지지 않았는지"를 통째로 검증할 수 있다.
 * - 이 테스트는 DB 연결 등 application.yaml의 설정이 유효해야 통과한다.
 */
@SpringBootTest
class NetwatchApplicationTests {

	/**
	 * 컨텍스트가 정상적으로 로딩되는지만 확인한다.
	 *
	 * <p>본문이 비어 있는 이유: 컨텍스트 로딩 중 오류(빈 생성 실패, 순환 참조,
	 * 설정 오류 등)가 있으면 테스트 메서드 실행 전에 이미 실패하기 때문에
	 * 별도의 검증(assert) 코드가 필요 없다.
	 */
	@Test
	void contextLoads() {
	}

}
