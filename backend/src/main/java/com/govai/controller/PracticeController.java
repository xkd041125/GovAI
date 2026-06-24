package com.govai.controller;

import com.govai.common.PageResult;
import com.govai.common.Result;
import com.govai.dto.request.PracticeSubmitRequest;
import com.govai.dto.response.PracticeStatsDTO;
import com.govai.dto.response.SubmitResultDTO;
import com.govai.entity.Question;
import com.govai.security.SecurityUtils;
import com.govai.service.PracticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@Slf4j
@RestController
@RequestMapping("/api/practice")
@Tag(name = "刷题练习")
public class PracticeController {

    @Autowired
    private PracticeService practiceService;

    @GetMapping("/questions")
    @Operation(summary = "分页获取题目")
    public Result<PageResult<Question>> getQuestions(
            @RequestParam(name = "type", required = false) String type,
            @RequestParam(name = "difficulty", required = false) Integer difficulty,
            @RequestParam(name = "page", defaultValue = "1") Long page,
            @RequestParam(name = "size", defaultValue = "10") Long size) {
        PageResult<Question> result = practiceService.getQuestions(type, difficulty, page, size);
        return Result.success(result);
    }

    @PostMapping("/submit")
    @Operation(summary = "提交答案")
    public Result<SubmitResultDTO> submitAnswer(@Valid @RequestBody PracticeSubmitRequest req) {
        Long userId = SecurityUtils.getCurrentUserId();
        SubmitResultDTO result = practiceService.submitAnswer(userId, req);
        return Result.success(result);
    }

    @GetMapping("/stats")
    @Operation(summary = "获取刷题统计")
    public Result<PracticeStatsDTO> getStats() {
        Long userId = SecurityUtils.getCurrentUserId();
        PracticeStatsDTO stats = practiceService.getStats(userId);
        return Result.success(stats);
    }
}
