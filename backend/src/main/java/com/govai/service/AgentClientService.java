package com.govai.service;

import com.govai.dto.response.ChatResultDTO;
import com.govai.dto.response.FollowUpDTO;
import com.govai.dto.response.InterviewQuestionDTO;
import com.govai.dto.response.InterviewResultDTO;

import java.util.List;
import java.util.Map;

/**
 * Agent 微服务客户端接口
 *
 * 封装对 Python LangChain/LangGraph 微服务的 HTTP 调用。
 * 如果 Agent 服务不可用，调用方应降级到 DeepSeekService 的直接调用。
 */
public interface AgentClientService {

    /**
     * 调用 Agent 微服务进行通用对话
     */
    String chat(String question, List<Map<String, String>> history);

    /**
     * 调用 Agent 微服务进行 RAG 政策问答
     */
    ChatResultDTO ragAsk(String question);

    /**
     * 调用 Agent 微服务生成面试题
     */
    InterviewQuestionDTO generateInterviewQuestion(String positionCategory);

    /**
     * 调用 Agent 微服务进行面试评分
     */
    InterviewResultDTO evaluateInterview(String question, String answer, String positionCategory);

    /**
     * 调用 Agent 微服务生成追问
     */
    FollowUpDTO generateInterviewFollowup(String question, String answer, int previousScore, String positionCategory);

    /**
     * 检查 Agent 微服务是否可用
     */
    boolean isAvailable();
}
