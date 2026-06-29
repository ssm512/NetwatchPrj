package com.ssm.netwatch.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan("com.ssm.netwatch.*.mapper")
public class MyBatisConfig {
}
