package com.ssm.netwatch.auth.mapper;

import com.ssm.netwatch.auth.domain.User;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper {

    User findByLoginId(String loginId);

    void incrementLoginFailCount(String loginId);

    void lockAccount(String loginId);

    void resetLoginFailCount(String loginId);
}
