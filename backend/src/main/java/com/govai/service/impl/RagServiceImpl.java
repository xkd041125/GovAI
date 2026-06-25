package com.govai.service.impl;

import com.govai.dto.response.ChatResultDTO;
import com.govai.dto.response.ChatResultDTO.SourceDTO;
import com.govai.entity.PolicyDocument;
import com.govai.entity.RagChunk;
import com.govai.exception.AiServiceException;
import com.govai.mapper.PolicyDocumentMapper;
import com.govai.mapper.RagChunkMapper;
import com.govai.service.AgentClientService;
import com.govai.service.DeepSeekService;
import com.govai.service.RagService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RagServiceImpl implements RagService {

    @Autowired
    private PolicyDocumentMapper policyDocumentMapper;

    @Autowired
    private RagChunkMapper ragChunkMapper;

    @Autowired
    private DeepSeekService deepSeekService;

    @Autowired
    private AgentClientService agentClientService;

    private static final String SYSTEM_PROMPT =
            "你是浙江省公务员考试政策专家。请严格基于以下知识库内容回答问题，不得编造任何政策结论。" +
            "如果知识库中没有相关信息，必须明确告知用户「未检索到明确依据，建议查看最新公告或咨询招录单位」。" +
            "回答请引用来源文档标题。";

    @Override
    public ChatResultDTO ask(String question) {
        log.info("RAG问答请求: question={}", question);

        // 1. 优先使用 LangChain RAG Agent 微服务
        try {
            if (agentClientService.isAvailable()) {
                log.info("使用 Agent 微服务进行 RAG 问答");
                return agentClientService.ragAsk(question);
            }
        } catch (Exception e) {
            log.warn("Agent 微服务不可用，回退到本地 RAG: {}", e.getMessage());
        }

        // 2. 降级：本地 RAG 管道（policy_document LIKE 搜索 + DeepSeek）

        // 1. 从policy_document表搜索相关文档（关键词LIKE匹配标题和内容）
        List<PolicyDocument> matchedDocs = searchDocuments(question);

        if (matchedDocs == null || matchedDocs.isEmpty()) {
            log.info("未检索到匹配文档，question={}", question);
            return ChatResultDTO.builder()
                    .answer("未检索到明确依据，建议查看最新公告或咨询招录单位。")
                    .sources(Collections.emptyList())
                    .build();
        }

        // 2. 拼接context
        String context = buildContext(matchedDocs);

        // 3. 构造UserMessage
        String userMessage = "知识库内容：\n" + context + "\n\n用户问题：" + question;

        try {
            // 4. 调用DeepSeekService获取答案
            String answer = deepSeekService.chat(SYSTEM_PROMPT, userMessage);

            // 5. 收集来源文档信息
            List<SourceDTO> sources = matchedDocs.stream()
                    .map(doc -> SourceDTO.builder()
                            .title(doc.getTitle())
                            .source(doc.getSource())
                            .publishTime(doc.getPublishTime() != null ? doc.getPublishTime().toString() : "")
                            .excerpt(doc.getContent() != null && doc.getContent().length() > 200
                                    ? doc.getContent().substring(0, 200)
                                    : doc.getContent())
                            .build())
                    .collect(Collectors.toList());

            return ChatResultDTO.builder()
                    .answer(answer)
                    .sources(sources)
                    .build();
        } catch (AiServiceException e) {
            // 8. DeepSeek失败 -> 降级：返回Top文档原文片段
            log.warn("DeepSeek服务不可用，使用降级策略: {}", e.getMessage());
            return buildFallbackResult(matchedDocs);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void vectorizeDocument(Long documentId) {
        log.info("开始向量化文档: documentId={}", documentId);

        // 1. 查询文档
        PolicyDocument doc = policyDocumentMapper.selectById(documentId);
        if (doc == null) {
            log.warn("文档不存在: documentId={}", documentId);
            return;
        }

        try {
            // 2. 将文档内容切块
            List<String> chunks = splitDocument(doc.getContent(), doc.getTitle());

            // 3. 删除旧的chunk数据（如果存在）
            List<RagChunk> oldChunks = ragChunkMapper.selectByDocumentId(documentId);
            if (oldChunks != null && !oldChunks.isEmpty()) {
                oldChunks.forEach(chunk -> ragChunkMapper.deleteById(chunk.getId()));
            }

            // 4. 对每块生成向量并保存
            int chunkIndex = 0;
            for (String chunkText : chunks) {
                RagChunk chunk = new RagChunk();
                chunk.setDocumentId(documentId);
                chunk.setChunkText(chunkText);
                chunk.setChunkIndex(chunkIndex);
                // 使用文档ID+序号作为向量ID（后续可替换为真实向量ID）
                chunk.setVectorId(documentId + "_" + chunkIndex);
                chunk.setCreateTime(LocalDateTime.now());
                ragChunkMapper.insert(chunk);
                chunkIndex++;
            }

            // 5. 更新文档状态
            doc.setVectorStatus("PROCESSED");
            doc.setChunkCount(chunks.size());
            doc.setUpdateTime(LocalDateTime.now());
            policyDocumentMapper.updateById(doc);

            log.info("文档向量化完成: documentId={}, chunkCount={}", documentId, chunks.size());
        } catch (Exception e) {
            log.error("文档向量化失败: documentId={}", documentId, e);
            doc.setVectorStatus("FAILED");
            doc.setUpdateTime(LocalDateTime.now());
            policyDocumentMapper.updateById(doc);
            throw new AiServiceException("文档向量化失败：" + e.getMessage());
        }
    }

    @Override
    public void vectorizeAllPending() {
        log.info("开始批量向量化所有待处理文档");
        List<PolicyDocument> pendingDocs = policyDocumentMapper.selectByVectorStatus("PENDING");
        if (pendingDocs == null || pendingDocs.isEmpty()) {
            log.info("没有待处理的文档需要向量化");
            return;
        }
        for (PolicyDocument doc : pendingDocs) {
            try {
                vectorizeDocument(doc.getId());
            } catch (Exception e) {
                log.error("文档向量化失败(继续处理下一个): documentId={}", doc.getId(), e);
            }
        }
        log.info("批量向量化完成，共处理 {} 个文档", pendingDocs.size());
    }

    /**
     * 搜索相关文档（多关键词组合搜索 + 相关性排序）
     *
     * 从用户问题中提取关键词，对标题和内容进行多关键词OR匹配，
     * 按匹配关键词数量和发布时间综合排序。
     */
    private List<PolicyDocument> searchDocuments(String question) {
        // 1. 提取关键词：按中文标点和空格分词，过滤停用词和短词
        List<String> keywords = extractKeywords(question);

        if (keywords.isEmpty()) {
            // 如果没有提取到有效关键词，回退到原始问题模糊搜索
            return policyDocumentMapper.selectList(
                    new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PolicyDocument>()
                            .like(PolicyDocument::getTitle, question)
                            .or()
                            .like(PolicyDocument::getContent, question)
                            .orderByDesc(PolicyDocument::getPublishTime)
            );
        }

        log.info("RAG搜索关键词: {}", keywords);

        // 2. 用所有关键词组合搜索
        com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<PolicyDocument> wrapper =
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<>();

        // 对每个关键词在标题和内容中进行OR匹配
        for (int i = 0; i < keywords.size(); i++) {
            String kw = keywords.get(i);
            if (i == 0) {
                wrapper.like(PolicyDocument::getTitle, kw)
                       .or()
                       .like(PolicyDocument::getContent, kw);
            } else {
                wrapper.or()
                       .like(PolicyDocument::getTitle, kw)
                       .or()
                       .like(PolicyDocument::getContent, kw);
            }
        }
        wrapper.orderByDesc(PolicyDocument::getPublishTime);

        List<PolicyDocument> results = policyDocumentMapper.selectList(wrapper);

        // 3. 按相关性排序：匹配关键词多的文档排在前面
        if (results != null && results.size() > 1) {
            results.sort((a, b) -> {
                int scoreA = countKeywordMatches(a, keywords);
                int scoreB = countKeywordMatches(b, keywords);
                return Integer.compare(scoreB, scoreA); // 降序
            });
        }

        log.info("RAG搜索结果: {} 篇文档", results != null ? results.size() : 0);
        return results;
    }

    /**
     * 从问题中提取关键词
     */
    private List<String> extractKeywords(String question) {
        if (question == null || question.isEmpty()) {
            return Collections.emptyList();
        }

        // 常见停用词
        Set<String> stopWords = new HashSet<>(Arrays.asList(
            "的", "了", "在", "是", "我", "有", "和", "就", "不", "人", "都", "一",
            "一个", "上", "也", "很", "到", "说", "要", "去", "你", "会", "着",
            "没有", "看", "好", "自己", "这", "吗", "呢", "吧", "啊", "哦", "嗯",
            "可以", "什么", "怎么", "哪些", "哪个", "如何", "为什么", "请问",
            "能", "能够", "应该", "需要", "是不是", "有没有", "能否", "是否",
            "关于", "对于", "根据", "按照", "通过", "经过", "为了", "由于",
            "帮", "帮忙", "告诉", "说明", "介绍", "解释", "分析", "详细"
        ));

        // 按中文标点、空格、英文标点分词
        String[] tokens = question.split("[，。！？、；：\\s,!\\.?;:]+");

        List<String> keywords = new ArrayList<>();
        for (String token : tokens) {
            String trimmed = token.trim();
            // 过滤停用词和过短/过长的词
            if (trimmed.length() >= 2 && trimmed.length() <= 15
                    && !stopWords.contains(trimmed)) {
                keywords.add(trimmed);
            }
        }

        // 如果关键词太少，尝试提取子词（2-4字滑动窗口）
        if (keywords.size() < 2 && question.length() >= 4) {
            String cleaned = question.replaceAll("[，。！？、；：\\s,!\\.?;:，的了吗呢吧啊哦嗯可以什么怎么哪些哪个如何请问能否是否]+", "");
            for (int i = 0; i <= cleaned.length() - 2; i++) {
                int end = Math.min(i + 4, cleaned.length());
                for (int j = i + 2; j <= end; j++) {
                    String sub = cleaned.substring(i, j);
                    if (!stopWords.contains(sub) && sub.length() >= 2) {
                        keywords.add(sub);
                    }
                }
            }
            // 去重并限制数量
            keywords = keywords.stream().distinct().limit(10).collect(Collectors.toList());
        }

        return keywords;
    }

    /**
     * 计算文档与关键词的匹配得分
     */
    private int countKeywordMatches(PolicyDocument doc, List<String> keywords) {
        String title = doc.getTitle() != null ? doc.getTitle().toLowerCase() : "";
        String content = doc.getContent() != null ? doc.getContent().toLowerCase() : "";

        int score = 0;
        for (String kw : keywords) {
            String lowerKw = kw.toLowerCase();
            if (title.contains(lowerKw)) {
                score += 3; // 标题匹配权重更高
            }
            if (content.contains(lowerKw)) {
                score += 1;
            }
        }
        return score;
    }

    /**
     * 拼接上下文
     */
    private String buildContext(List<PolicyDocument> docs) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < docs.size(); i++) {
            PolicyDocument doc = docs.get(i);
            sb.append("【文档").append(i + 1).append("】标题：").append(doc.getTitle()).append("\n");
            sb.append("来源：").append(doc.getSource()).append("\n");
            sb.append("内容：").append(doc.getContent()).append("\n\n");
        }
        return sb.toString();
    }

    /**
     * 文档切分：按段落切分，每500-800字一块，保留标题+序号
     */
    private List<String> splitDocument(String content, String title) {
        List<String> chunks = new ArrayList<>();
        if (content == null || content.isEmpty()) {
            return chunks;
        }

        // 按句号、换行、分号等切分
        String[] sentences = content.split("[。！？\n；;]");
        StringBuilder currentChunk = new StringBuilder();
        int chunkSize = 0;

        for (String sentence : sentences) {
            String trimmed = sentence.trim();
            if (trimmed.isEmpty()) {
                continue;
            }

            // 加分隔符
            String textToAdd = trimmed + "。";
            if (currentChunk.length() > 0) {
                textToAdd = textToAdd;
            }

            // 如果当前块加上新句子超过800字，则保存当前块并开始新块
            if (chunkSize + trimmed.length() > 800 && chunkSize > 0) {
                // 确保块不低于500字（除非是最后一块）
                if (chunkSize >= 500) {
                    chunks.add(currentChunk.toString().trim());
                    currentChunk = new StringBuilder();
                    chunkSize = 0;
                }
            }

            if (currentChunk.length() == 0) {
                // 新块开头加上标题标识
                currentChunk.append("【").append(title).append("】");
            }
            currentChunk.append(trimmed).append("。");
            chunkSize += trimmed.length();
        }

        // 处理最后一块
        if (currentChunk.length() > 0) {
            chunks.add(currentChunk.toString().trim());
        }

        // 如果切分结果为空（内容太短），直接整段作为一块
        if (chunks.isEmpty() && content.length() > 0) {
            chunks.add("【" + title + "】" + content);
        }

        log.debug("文档切分完成: title={}, chunks={}", title, chunks.size());
        return chunks;
    }

    /**
     * 降级策略：返回Top文档原文片段
     */
    private ChatResultDTO buildFallbackResult(List<PolicyDocument> docs) {
        int limit = Math.min(3, docs.size());
        List<PolicyDocument> topDocs = docs.subList(0, limit);

        StringBuilder fallbackAnswer = new StringBuilder();
        fallbackAnswer.append("AI模型暂不可用，以下为知识库原文片段供参考：\n\n");
        for (int i = 0; i < topDocs.size(); i++) {
            PolicyDocument doc = topDocs.get(i);
            fallbackAnswer.append("【").append(i + 1).append("】").append(doc.getTitle()).append("\n");
            String excerpt = doc.getContent();
            if (excerpt != null && excerpt.length() > 300) {
                excerpt = excerpt.substring(0, 300) + "...";
            }
            fallbackAnswer.append(excerpt).append("\n\n");
        }

        List<SourceDTO> fallbackSources = topDocs.stream()
                .map(doc -> SourceDTO.builder()
                        .title(doc.getTitle())
                        .source(doc.getSource())
                        .publishTime(doc.getPublishTime() != null ? doc.getPublishTime().toString() : "")
                        .excerpt(doc.getContent() != null && doc.getContent().length() > 200
                                ? doc.getContent().substring(0, 200)
                                : doc.getContent())
                        .build())
                .collect(Collectors.toList());

        return ChatResultDTO.builder()
                .answer(fallbackAnswer.toString())
                .sources(fallbackSources)
                .build();
    }
}
