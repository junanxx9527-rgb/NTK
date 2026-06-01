package com.campushub;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 局域精准信息整合与传达平台 · 校内信息中枢
 *
 * 模块化单体：按领域分包（identity / authority / content / audience /
 * review / delivery / notify / receipt / search / security / audit），
 * 同进程部署，靠包边界与领域服务隔离。
 */
@SpringBootApplication
@EnableScheduling
public class CampusHubApplication {
    public static void main(String[] args) {
        SpringApplication.run(CampusHubApplication.class, args);
    }
}
