package com.govai.controller;

import com.govai.common.Result;
import com.govai.dto.request.RecommendRequest;
import com.govai.dto.response.RecommendResultDTO;
import com.govai.security.SecurityUtils;
import com.govai.service.RecommendationService;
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
@RequestMapping("/api/positions")
@Tag(name = "岗位推荐")
public class RecommendationController {

    @Autowired
    private RecommendationService recommendationService;

    @PostMapping("/recommend")
    @Operation(summary = "智能岗位推荐（两阶段筛选+加权评分）")
    public Result<RecommendResultDTO> recommend(@Valid @RequestBody RecommendRequest req) {
        // 获取当前登录用户ID（未登录则为null）
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("岗位推荐请求: userId={}, req={}", userId, req);

        RecommendResultDTO result = recommendationService.recommend(req, userId);
        return Result.success(result);
    }
}
