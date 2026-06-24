package com.govai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.govai.config.AgentServiceConfig;
import com.govai.dto.response.ChatResultDTO;
import com.govai.dto.response.ChatResultDTO.SourceDTO;
import com.govai.dto.response.FollowUpDTO;
import com.govai.dto.response.InterviewQuestionDTO;
import com.govai.dto.response.InterviewResultDTO;
import com.govai.exception.AiServiceException;
import com.govai.service.AgentClientService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Agent 微服务客户端实现
 *
 * 通过 HTTP 调用 Python LangChain/LangGraph 微服务。
 * 每个方法都有 try-catch，调用方可以根据异常进行降级处理。
 */
@Slf4j
@Service
public class AgentClientServiceImpl implements AgentClientService {

    @Autowired
    @Qualifier("agentRestTemplate")
    private RestTemplate agentRestTemplate;

    @Autowired
    private AgentServiceConfig agentConfig;

    @Autowired
    private ObjectMapper objectMapper;

    @Override
    public String chat(String question, List<Map<String, String>> history) {
        try {
            String url = agentConfig.getAgentServiceUrl() + "/agent/chat";

            ObjectNode body = objectMapper.createObjectNode();
            body.put("question", question);
            if (history != null && !history.isEmpty()) {
                ArrayNode historyArray = objectMapper.createArrayNode();
                for (Map<String, String> msg : history) {
                    ObjectNode msgNode = objectMapper.createObjectNode();
                    msgNode.put("role", msg.get("role"));
                    msgNode.put("content", msg.get("content"));
                    historyArray.add(msgNode);
                }
                body.set("history", historyArray);
            }

            String response = agentRestTemplate.postForObject(url,
                    objectMapper.writeValueAsString(body), String.class);

            JsonNode root = objectMapper.readTree(response);
            return root.get("answer").asText();
        } catch (Exception e) {
            log.warn("Agent 微服务 chat 调用失败: {}", e.getMessage());
            throw new AiServiceException("Agent service unavailable", e);
        }
    }

    @Override
    public ChatResultDTO ragAsk(String question) {
        try {
            String url = agentConfig.getAgentServiceUrl() + "/agent/rag/ask";

            ObjectNode body = objectMapper.createObjectNode();
            body.put("question", question);

            String response = agentRestTemplate.postForObject(url,
                    objectMapper.writeValueAsString(body), String.class);

            JsonNode root = objectMapper.readTree(response);
            String answer = root.get("answer").asText();

            List<SourceDTO> sources = new ArrayList<>();
            if (root.has("sources") && root.get("sources").isArray()) {
                for (JsonNode src : root.get("sources")) {
                    sources.add(SourceDTO.builder()
                            .title(src.has("title") ? src.get("title").asText() : "")
                            .source(src.has("source") ? src.get("source").asText() : "")
                            .publishTime(src.has("publish_time") ? src.get("publish_time").asText() : "")
                            .excerpt(src.has("excerpt") ? src.get("excerpt").asText() : "")
                            .build());
                }
            }

            return ChatResultDTO.builder()
                    .answer(answer)
                    .sources(sources)
                    .build();
        } catch (Exception e) {
            log.warn("Agent 微服务 ragAsk 调用失败: {}", e.getMessage());
            throw new AiServiceException("Agent service unavailable", e);
        }
    }

    @Override
    public InterviewQuestionDTO generateInterviewQuestion(String positionCategory) {
        try {
            String url = agentConfig.getAgentServiceUrl() + "/agent/interview/question";

            ObjectNode body = objectMapper.createObjectNode();
            body.put("position_category", positionCategory);

            String response = agentRestTemplate.postForObject(url,
                    objectMapper.writeValueAsString(body), String.class);

            JsonNode root = objectMapper.readTree(response);
            String question = root.get("question").asText();

            List<String> tips = new ArrayList<>();
            if (root.has("tips") && root.get("tips").isArray()) {
                for (JsonNode tip : root.get("tips")) {
                    tips.add(tip.asText());
                }
            }

            return InterviewQuestionDTO.builder()
                    .positionName(positionCategory)
                    .question(question)
                    .tips(tips)
                    .build();
        } catch (Exception e) {
            log.warn("Agent 微服务 generateQuestion 调用失败: {}", e.getMessage());
            throw new AiServiceException("Agent service unavailable", e);
        }
    }

    @Override
    public InterviewResultDTO evaluateInterview(String question, String answer, String positionCategory) {
        try {
            String url = agentConfig.getAgentServiceUrl() + "/agent/interview/evaluate";

            ObjectNode body = objectMapper.createObjectNode();
            body.put("question", question);
            body.put("answer", answer);
            body.put("position_category", positionCategory);

            String response = agentRestTemplate.postForObject(url,
                    objectMapper.writeValueAsString(body), String.class);

            JsonNode root = objectMapper.readTree(response);

            // 解析 dimensions
            Map<String, Integer> dimensions = new LinkedHashMap<>();
            if (root.has("dimensions")) {
                JsonNode dims = root.get("dimensions");
                Iterator<String> fieldNames = dims.fieldNames();
                while (fieldNames.hasNext()) {
                    String key = fieldNames.next();
                    dimensions.put(key, dims.get(key).asInt());
                }
            }

            return InterviewResultDTO.builder()
                    .positionName(positionCategory)
                    .question(question)
                    .score(root.has("score") ? root.get("score").asInt() : 0)
                    .dimensions(dimensions)
                    .followUp(root.has("follow_up") ? root.get("follow_up").asText() : "")
                    .report(root.has("report") ? root.get("report").asText() : "")
                    .build();
        } catch (Exception e) {
            log.warn("Agent 微服务 evaluate 调用失败: {}", e.getMessage());
            throw new AiServiceException("Agent service unavailable", e);
        }
    }

    @Override
    public FollowUpDTO generateInterviewFollowup(String question, String answer,
                                                  int previousScore, String positionCategory) {
        try {
            String url = agentConfig.getAgentServiceUrl() + "/agent/interview/followup";

            ObjectNode body = objectMapper.createObjectNode();
            body.put("question", question);
            body.put("answer", answer);
            body.put("previous_score", previousScore);
            body.put("position_category", positionCategory);

            String response = agentRestTemplate.postForObject(url,
                    objectMapper.writeValueAsString(body), String.class);

            JsonNode root = objectMapper.readTree(response);
            return FollowUpDTO.builder()
                    .followUp(root.has("follow_up") ? root.get("follow_up").asText() : "")
                    .build();
        } catch (Exception e) {
            log.warn("Agent 微服务 followup 调用失败: {}", e.getMessage());
            throw new AiServiceException("Agent service unavailable", e);
        }
    }

    @Override
    public boolean isAvailable() {
        try {
            String url = agentConfig.getAgentServiceUrl() + "/health";
            String response = agentRestTemplate.getForObject(url, String.class);
            return response != null && response.contains("ok");
        } catch (Exception e) {
            return false;
        }
    }
}
