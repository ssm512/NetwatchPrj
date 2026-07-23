package com.ssm.netwatch.auth.domain;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * 사용자 정보를 나타내는 도메인 클래스.
 *
 * <p>DB의 USERS 테이블 한 행(row)과 1:1로 대응하며,
 * MyBatis가 SELECT 결과를 이 객체에 담아준다(컬럼명 ↔ 필드명 매핑).
 *
 * <p>[학습 포인트 - Lombok 어노테이션]
 * 컴파일 시점에 반복적인 코드를 자동 생성해 주는 라이브러리다.
 * - {@code @Getter}/{@code @Setter}: 모든 필드에 대해 getUserId(), setUserId(...) 같은
 *   접근자 메서드를 생성한다. boolean 필드는 isEnabled() 형태로 생성된다.
 * - {@code @NoArgsConstructor}: 파라미터 없는 기본 생성자 생성.
 *   MyBatis가 결과 객체를 만들 때 기본 생성자가 필요하다.
 * - {@code @AllArgsConstructor}: 모든 필드를 파라미터로 받는 생성자 생성.
 *   {@code @Builder}가 내부적으로 이 생성자를 사용한다.
 * - {@code @Builder}: User.builder().loginId("admin").build() 같은
 *   빌더 패턴 사용 가능. 필드가 많을 때 가독성이 좋고 순서 실수를 방지한다.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    private Long userId;             // PK. DB에서 BIGSERIAL로 자동 증가 (user_id 컬럼)
    private String loginId;          // 로그인 시 입력하는 ID. UNIQUE 제약 (login_id 컬럼)
    private String password;         // 암호화된 비밀번호 (BCrypt). 평문은 절대 저장하지 않는다
    private String userName;         // 화면에 표시할 사용자 이름
    private String role;             // 권한 (예: ADMIN, USER). Security에서 "ROLE_" 접두사를 붙여 사용
    private boolean enabled;         // 계정 활성화 여부. false면 로그인 자체가 거부된다 (DisabledException)
    private int loginFailCount;      // 연속 로그인 실패 횟수. 성공 시 0으로 초기화
    private boolean accountLocked;   // 계정 잠금 여부 (실패 5회 시 잠김 → LockedException 발생)
    private LocalDateTime createdAt; // 생성 시각. DB의 TIMESTAMP 컬럼과 매핑
    private LocalDateTime updatedAt; // 마지막 수정 시각
}
