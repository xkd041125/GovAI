package com.govai.controller;

import com.govai.common.Result;
import com.govai.entity.PolicyDocument;
import com.govai.exception.BusinessException;
import com.govai.common.ErrorCode;
import com.govai.mapper.PolicyDocumentMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 内部服务接口 — 仅供 Agent 微服务调用，通过 X-Internal-Key 认证
 */
@Slf4j
@RestController
@RequestMapping("/api/internal")
@Tag(name = "内部服务接口")
public class InternalController {

    private final PolicyDocumentMapper policyDocumentMapper;

    @Value("${app.internal-api-key:}")
    private String internalApiKey;

    public InternalController(PolicyDocumentMapper policyDocumentMapper) {
        this.policyDocumentMapper = policyDocumentMapper;
    }

    private void verifyInternalKey(String key) {
        if (internalApiKey == null || internalApiKey.isEmpty()) {
            // 未配置内部密钥时拒绝访问，防止接口被未授权调用
            throw new BusinessException(ErrorCode.FORBIDDEN, "内部服务密钥未配置，禁止访问");
        }
        if (key == null || !key.equals(internalApiKey)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无效的内部服务密钥");
        }
    }

    @GetMapping("/policy-documents")
    @Operation(summary = "获取全部政策文档（供Agent同步）")
    public Result<List<PolicyDocument>> getPolicyDocuments(
            @RequestHeader(value = "X-Internal-Key", required = false) String internalKey) {
        verifyInternalKey(internalKey);
        List<PolicyDocument> docs = policyDocumentMapper.selectAllForSync();
        log.info("Agent同步政策文档: count={}", docs.size());
        return Result.success(docs);
    }
}
