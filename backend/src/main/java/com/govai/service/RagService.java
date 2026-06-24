package com.govai.service;

import com.govai.dto.response.ChatResultDTO;

public interface RagService {

    /**
     * RAG问答完整流程
     *
     * @param question 用户问题
     * @return 包含答案和引用来源的结果
     */
    ChatResultDTO ask(String question);

    /**
     * 对指定文档进行向量化处理
     *
     * @param documentId 文档ID
     */
    void vectorizeDocument(Long documentId);

    /**
     * 对所有待处理的文档进行向量化
     */
    void vectorizeAllPending();
}
