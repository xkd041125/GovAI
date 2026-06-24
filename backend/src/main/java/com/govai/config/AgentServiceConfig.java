package com.govai.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * Agent 微服务 HTTP 客户端配置
 *
 * 调用 Python LangChain/LangGraph 微服务
 */
@Configuration
public class AgentServiceConfig {

    @Value("${agent-service.url:http://localhost:8000}")
    private String agentServiceUrl;

    @Value("${agent-service.enabled:true}")
    private boolean enabled;

    @Bean("agentRestTemplate")
    public RestTemplate agentRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(10_000);   // 连接超时 10 秒
        factory.setReadTimeout(90_000);      // 读取超时 90 秒 (LLM 调用可能较慢)

        RestTemplate restTemplate = new RestTemplate(factory);
        return restTemplate;
    }

    public String getAgentServiceUrl() {
        return agentServiceUrl;
    }

    public boolean isEnabled() {
        return enabled;
    }
}
