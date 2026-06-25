package com.govai.controller;

import com.govai.common.Result;
import com.govai.dto.response.DailyRecommendDTO;
import com.govai.service.DailyRecommendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/daily")
@Tag(name = "每日推荐", description = "每日成语推荐与时事热点")
public class DailyRecommendController {

    @Autowired
    private DailyRecommendService dailyRecommendService;

    @GetMapping
    @Operation(summary = "获取今日推荐", description = "返回今日的成语推荐和时事热点列表")
    public Result<DailyRecommendDTO> getTodayRecommend() {
        DailyRecommendDTO result = dailyRecommendService.getTodayRecommend();
        return Result.success(result);
    }
}
