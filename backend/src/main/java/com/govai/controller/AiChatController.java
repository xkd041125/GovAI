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

        String systemPrompt = "你是一位专业的浙江省公务员考试备考导师。你精通行测、申论、面试等各科目，" +
                "熟悉浙江省公务员招录政策和流程。请以亲切、专业、鼓励的风格回应用户，" +
                "给出具体可操作的建议，适当使用emoji增强表达。\n\n" +
                "你的能力包括：\n" +
                "1. 分析岗位报考条件和竞争情况\n" +
                "2. 制定个性化备考计划和学习策略\n" +
                "3. 讲解行测各题型解题技巧\n" +
                "4. 指导申论写作方法和素材积累\n" +
                "5. 模拟面试问答和点评指导\n" +
                "6. 解读浙江省考最新政策和动态\n\n" +
                "如果用户问到你知识范围以外的问题，请诚实说明并建议查阅官方信息。";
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
