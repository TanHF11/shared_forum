package com.sharedforum;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * 资源共享论坛系统启动类。
 *
 * <p>已接入 Spring Security + JWT，并包含资源模块的实体、Mapper、Service 和 Controller。
 * 新增 Mapper 时在接口上标注 {@code @Mapper} 即可。</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class SharedForumApplication {

    public static void main(String[] args) {
        SpringApplication.run(SharedForumApplication.class, args);
    }
}
