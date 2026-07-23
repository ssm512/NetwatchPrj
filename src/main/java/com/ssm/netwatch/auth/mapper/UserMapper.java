package com.ssm.netwatch.auth.mapper;

import com.ssm.netwatch.auth.domain.User;
import org.apache.ibatis.annotations.Mapper;

/**
 * USERS 테이블에 대한 MyBatis 매퍼.
 *
 * <p>[학습 포인트 - MyBatis 매퍼의 동작 원리]
 * - {@code @Mapper}: MyBatis가 이 인터페이스를 스캔해서 구현체(프록시 객체)를
 *   런타임에 자동 생성하고 Spring 빈으로 등록한다. 개발자가 구현 클래스를 만들지 않는다.
 * - 실제 SQL은 src/main/resources/mapper/UserMapper.xml 에 작성한다.
 *   XML의 namespace가 이 인터페이스의 풀네임(com.ssm.netwatch.auth.mapper.UserMapper),
 *   XML의 id가 메서드 이름과 일치해야 연결된다.
 * - 메서드 호출 시 흐름: 인터페이스 메서드 호출 → 프록시가 같은 id의 SQL 실행
 *   → 결과를 반환 타입(User 등)에 매핑해서 돌려준다.
 */
@Mapper
public interface UserMapper {

    /**
     * 로그인 ID로 사용자를 조회한다.
     *
     * <p>XML의 {@code <select id="findByLoginId" resultType="...User">}와 연결.
     * 파라미터가 1개면 XML에서 #{loginId} 형태로 바로 참조할 수 있다.
     * 조회 결과가 없으면 예외가 아니라 null을 반환하므로 호출부에서 null 체크가 필요하다.
     *
     * @param loginId 로그인 ID
     * @return 사용자 정보, 없으면 null
     */
    User findByLoginId(String loginId);

    /**
     * 새 사용자를 등록한다.
     *
     * <p>파라미터가 객체이므로 XML에서 #{loginId}, #{password}처럼
     * 필드명으로 바로 접근한다. PK(user_id)는 BIGSERIAL이 자동 생성.
     *
     * @param user 등록할 사용자 정보
     */
    void insert(User user);

    /**
     * 로그인 실패 횟수를 1 증가시킨다.
     *
     * <p>UPDATE 문에 해당. SET login_fail_count = login_fail_count + 1 처럼
     * DB에서 직접 증가시키면 "조회 후 +1 저장" 방식보다 동시성 문제에 안전하다.
     * 반환 타입 void: 영향받은 행 수가 필요하면 int로 선언할 수도 있다.
     *
     * @param loginId 로그인 ID
     */
    void incrementLoginFailCount(String loginId);

    /**
     * 계정을 잠금 상태로 변경한다.
     *
     * <p>account_locked 컬럼을 true로 갱신하는 UPDATE 문.
     * CustomUserDetailsService에서 실패 횟수가 임계치(5회)에 도달했을 때 호출된다.
     *
     * @param loginId 로그인 ID
     */
    void lockAccount(String loginId);

    /**
     * 로그인 실패 횟수를 0으로 초기화한다.
     *
     * <p>로그인 성공 시 호출된다. "연속" 실패 횟수이므로
     * 한 번이라도 성공하면 카운트를 리셋해야 한다.
     *
     * @param loginId 로그인 ID
     */
    void resetLoginFailCount(String loginId);
}
