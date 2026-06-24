package com.govai.service;

import com.govai.dto.request.ChatRequest.ChatMessage;

import java.util.List;

public interface DeepSeekService {

    /**
     * 通用聊天
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @return AI回复内容
     */
    String chat(String systemPrompt, String userMessage);

    /**
     * JSON模式调用
     *
     * @param systemPrompt 系统提示词
     * @param userMessage  用户消息
     * @return JSON格式的AI回复内容
     */
    String chatWithJsonMode(String systemPrompt, String userMessage);

    /**
     * 多轮对话
     *
     * @param systemPrompt 系统提示词
     * @param history      历史消息列表
     * @param userMessage  用户当前消息
     * @return AI回复内容
     */
    String chatWithContext(String systemPrompt, List<ChatMessage> history, String userMessage);
}
