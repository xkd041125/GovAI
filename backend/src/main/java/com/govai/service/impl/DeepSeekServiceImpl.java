package com.govai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.govai.config.DeepSeekConfig;
import com.govai.dto.request.ChatRequest.ChatMessage;
import com.govai.exception.AiServiceException;
import com.govai.service.DeepSeekService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Slf4j
@Service
public class DeepSeekServiceImpl implements DeepSeekService {

    @Autowired
    @Qualifier("deepSeekRestTemplate")
    private RestTemplate restTemplate;

    @Autowired
    private DeepSeekConfig deepSeekConfig;

    @Autowired
    private ObjectMapper objectMapper;

    private static final String CHAT_ENDPOINT = "/chat/completions";

    @Override
    public String chat(String systemPrompt, String userMessage) {
        return doChat(systemPrompt, userMessage, null, false);
    }

    @Override
    public String chatWithJsonMode(String systemPrompt, String userMessage) {
        return doChat(systemPrompt, userMessage, null, true);
    }

    @Override
    public String chatWithContext(String systemPrompt, List<ChatMessage> history, String userMessage) {
        return doChat(systemPrompt, userMessage, history, false);
    }

    /**
     * 核心调用方法
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @param history      历史消息（可选）
     * @param jsonMode     是否启用JSON模式
     * @return AI回复内容
     */
    private String doChat(String systemPrompt, String userMessage, List<ChatMessage> history, boolean jsonMode) {
        try {
            String url = deepSeekConfig.getBaseUrl() + CHAT_ENDPOINT;
            String requestBody = buildRequestBody(systemPrompt, userMessage, history, jsonMode);

            log.debug("DeepSeek请求: url={}, bodyLength={}", url, requestBody != null ? requestBody.length() : 0);

            String response = restTemplate.postForObject(url, requestBody, String.class);

            log.debug("DeepSeek响应: length={}", response != null ? response.length() : 0);

            return parseResponse(response);
        } catch (RestClientException e) {
            log.error("DeepSeek API调用失败: {}", e.getMessage(), e);
            throw new AiServiceException("DeepSeek API调用失败：" + e.getMessage());
        } catch (Exception e) {
            log.error("DeepSeek服务异常: {}", e.getMessage(), e);
            throw new AiServiceException("DeepSeek服务异常：" + e.getMessage());
        }
    }

    /**
     * 构建请求体JSON
     */
    private String buildRequestBody(String systemPrompt, String userMessage,
                                    List<ChatMessage> history, boolean jsonMode) {
        try {
            ObjectNode root = objectMapper.createObjectNode();
            root.put("model", deepSeekConfig.getModel());
            root.put("temperature", 0.3);
            root.put("max_tokens", 2048);

            // 构建messages数组
            ArrayNode messages = objectMapper.createArrayNode();

            // 系统提示词
            ObjectNode systemNode = objectMapper.createObjectNode();
            systemNode.put("role", "system");
            systemNode.put("content", systemPrompt);
            messages.add(systemNode);

            // 历史消息
            if (history != null) {
                for (ChatMessage msg : history) {
                    ObjectNode historyNode = objectMapper.createObjectNode();
                    historyNode.put("role", msg.getRole());
                    historyNode.put("content", msg.getContent());
                    messages.add(historyNode);
                }
            }

            // 用户当前消息
            ObjectNode userNode = objectMapper.createObjectNode();
            userNode.put("role", "user");
            userNode.put("content", userMessage);
            messages.add(userNode);

            root.set("messages", messages);

            // JSON模式
            if (jsonMode) {
                ObjectNode responseFormat = objectMapper.createObjectNode();
                responseFormat.put("type", "json_object");
                root.set("response_format", responseFormat);
            }

            return objectMapper.writeValueAsString(root);
        } catch (Exception e) {
            log.error("构建请求体失败", e);
            throw new AiServiceException("构建请求体失败：" + e.getMessage());
        }
    }

    /**
     * 解析DeepSeek API响应，提取choices[0].message.content
     */
    private String parseResponse(String responseJson) {
        try {
            JsonNode root = objectMapper.readTree(responseJson);

            // 检查是否有error字段
            if (root.has("error")) {
                JsonNode error = root.get("error");
                String errorMsg = error.has("message") ? error.get("message").asText() : "未知错误";
                log.error("DeepSeek API返回错误: {}", errorMsg);
                throw new AiServiceException("DeepSeek API返回错误：" + errorMsg);
            }

            // 提取choices[0].message.content
            JsonNode choices = root.get("choices");
            if (choices == null || !choices.isArray() || choices.isEmpty()) {
                log.error("DeepSeek响应中无choices字段: {}", responseJson);
                throw new AiServiceException("DeepSeek响应格式异常：缺少choices");
            }

            JsonNode firstChoice = choices.get(0);
            JsonNode message = firstChoice.get("message");
            if (message == null) {
                log.error("DeepSeek响应中choices[0]无message: {}", responseJson);
                throw new AiServiceException("DeepSeek响应格式异常：缺少message");
            }

            JsonNode content = message.get("content");
            if (content == null) {
                log.error("DeepSeek响应中message无content: {}", responseJson);
                throw new AiServiceException("DeepSeek响应格式异常：缺少content");
            }

            return content.asText();
        } catch (AiServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("解析DeepSeek响应失败: {}", e.getMessage(), e);
            throw new AiServiceException("解析DeepSeek响应失败：" + e.getMessage());
        }
    }
}
