package com.govai;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class GovAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(GovAiApplication.class, args);
        System.out.println("========================================");
        System.out.println("  GovAI 浙江省公务员智能备考系统");
        System.out.println("  后端服务启动成功!");
        System.out.println("  API文档: http://localhost:8080/swagger-ui.html");
        System.out.println("========================================");
    }
}
