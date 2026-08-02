package com.ssm.netwatch.diagnosis.mapper;

import com.ssm.netwatch.diagnosis.domain.Diagnosis;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DIAGNOSES 테이블에 대한 MyBatis 매퍼.
 *
 * <p>SQL은 src/main/resources/mapper/diagnosis/DiagnosisMapper.xml 에 작성한다.
 */
@Mapper
public interface DiagnosisMapper {

    /**
     * 종합 진단 결과를 저장한다.
     *
     * @param diagnosis 저장할 진단 결과
     */
    void insert(Diagnosis diagnosis);

    /**
     * 특정 웹사이트의 가장 최근 진단을 조회한다.
     * 중복 알림 방지(NOTI-06)와 진단 변경 감지(NOTI-07)의 비교 기준으로 사용한다.
     *
     * @param websiteId 웹사이트 ID
     * @return 최근 진단, 없으면 null
     */
    Diagnosis findLatestByWebsiteId(@Param("websiteId") Long websiteId);

    /**
     * 전체 진단 이력을 조회한다.
     *
     * @return 진단 이력 목록
     */
    List<Diagnosis> findAll();

    /**
     * 기간, 진단 코드 및 대상 웹사이트로 진단 이력을 조회한다. (INC-05)
     *
     * <p>모든 조건은 선택 사항 — null인 조건은 XML의 동적 SQL(&lt;if&gt;)에서
     * WHERE 절에 포함되지 않는다. 전부 null이면 findAll과 같다.
     *
     * @param websiteId     대상 웹사이트 ID (null이면 전체)
     * @param diagnosisCode 진단 코드 (null이면 전체)
     * @param from          진단 시각 시작 (null이면 제한 없음)
     * @param to            진단 시각 끝 (null이면 제한 없음)
     * @return 조건에 맞는 진단 이력 목록
     */
    List<Diagnosis> findByFilter(@Param("websiteId") Long websiteId,
                                 @Param("diagnosisCode") String diagnosisCode,
                                 @Param("from") LocalDateTime from,
                                 @Param("to") LocalDateTime to);
}
