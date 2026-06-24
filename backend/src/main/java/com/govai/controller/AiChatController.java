package com.govai.controller;

import com.govai.common.Result;
import com.govai.dto.request.ChatRequest;
import com.govai.dto.response.ChatResultDTO;
import com.govai.service.DeepSeekService;
import com.govai.service.RagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI智能问答", description = "通用AI问答与RAG政策问答")
public class AiChatController {

    @Autowired
    private DeepSeekService deepSeekService;

    @Autowired
    private RagService ragService;

    @PostMapping("/chat")
    @Operation(summary = "通用AI问答", description = "调用DeepSeek进行通用对话，不携带RAG知识库约束")
    public Result<String> chat(@Valid @RequestBody ChatRequest req) {
        log.info("通用AI问答请求: question={}", req.getQuestion());

        String systemPrompt = "你是一位智能助手，擅长解答公务员考试相关问题。请友好、专业地回应用户。";
        String answer;

        if (req.getHistory() != null && !req.getHistory().isEmpty()) {
            answer = deepSeekService.chatWithContext(systemPrompt, req.getHistory(), req.getQuestion());
        } else {
            answer = deepSeekService.chat(systemPrompt, req.getQuestion());
        }

        return Result.success(answer);
    }

    @PostMapping("/rag/ask")
    @Operation(summary = "RAG政策问答", description = "基于知识库进行政策文档检索增强问答")
    public Result<ChatResultDTO> askRag(@Valid @RequestBody ChatRequest req) {
        log.info("RAG政策问答请求: question={}", req.getQuestion());
        ChatResultDTO result = ragService.ask(req.getQuestion());
        return Result.success(result);
    }
}
