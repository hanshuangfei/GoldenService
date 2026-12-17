package com.golden.server;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;

// @SpringBootApplication 启用自动配置，并扫描com.golden.server及子包内的组件。
// exclude 关闭默认内存用户和随机密码；本项目已通过Account和Token实现自己的认证。
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class GoldenServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(GoldenServiceApplication.class, args);
	}

}
