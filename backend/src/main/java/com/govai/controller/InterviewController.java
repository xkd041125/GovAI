package com.govai.controller;

import com.govai.common.PageResult;
import com.govai.common.Result;
import com.govai.dto.request.InterviewEvaluateRequest;
import com.govai.dto.request.InterviewFollowupRequest;
import com.govai.dto.request.InterviewQuestionRequest;
import com.govai.dto.response.FollowUpDTO;
import com.govai.dto.response.InterviewQuestionDTO;
import com.govai.dto.response.InterviewResultDTO;
import com.govai.entity.InterviewRecord;
import com.govai.exception.BusinessException;
import com.govai.mapper.InterviewRecordMapper;
import com.govai.security.SecurityUtils;
import com.govai.service.InterviewService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/ai/interview")
@Tag(name = "AI面试", description = "面试题目生成、评分、追问及历史记录")
public class InterviewController {

    @Autowired
    private InterviewService interviewService;

    @Autowired
    private InterviewRecordMapper interviewRecordMapper;

    @PostMapping("/question")
    @Operation(summary = "生成面试题", description = "根据岗位类别生成一道结构化面试题")
    public Result<InterviewQuestionDTO> generateQuestion(@Valid @RequestBody InterviewQuestionRequest req) {
        log.info("生成面试题请求: positionCategory={}", req.getPositionCategory());
        InterviewQuestionDTO dto = interviewService.generateQuestion(req.getPositionCategory());
        return Result.success(dto);
    }

    @PostMapping("/evaluate")
    @Operation(summary = "面试评分", description = "对用户的面试回答进行多维度评分并保存记录")
    public Result<InterviewResultDTO> evaluate(@Valid @RequestBody InterviewEvaluateRequest req) {
        log.info("面试评分请求: question={}, answerLength={}",
                req.getQuestion(), req.getAnswer() != null ? req.getAnswer().length() : 0);
        InterviewResultDTO result = interviewService.evaluate(req);
        return Result.success(result);
    }

    @PostMapping("/followup")
    @Operation(summary = "生成追问", description = "基于上一轮回答生成针对性追问")
    public Result<FollowUpDTO> followup(@Valid @RequestBody InterviewFollowupRequest req) {
        log.info("追问请求: question={}, previousScore={}", req.getQuestion(), req.getPreviousScore());
        FollowUpDTO dto = interviewService.generateFollowup(req);
        return Result.success(dto);
    }

    @GetMapping("/records")
    @Operation(summary = "面试历史记录", description = "分页查询当前用户的面试记录")
    public Result<PageResult<InterviewRecord>> getRecords(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size) {
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("查询面试历史: userId={}, page={}, size={}", userId, page, size);

        Page<InterviewRecord> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<InterviewRecord> wrapper = new LambdaQueryWrapper<InterviewRecord>()
                .eq(InterviewRecord::getUserId, userId)
                .orderByDesc(InterviewRecord::getCreateTime);

        Page<InterviewRecord> result = interviewRecordMapper.selectPage(pageParam, wrapper);

        PageResult<InterviewRecord> pageResult = PageResult.of(
                result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
        return Result.success(pageResult);
    }

    @GetMapping("/records/{id}")
    @Operation(summary = "单条面试详情", description = "查询单条面试记录的详细信息")
    public Result<InterviewRecord> getRecord(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("查询面试详情: id={}, userId={}", id, userId);

        InterviewRecord record = interviewRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(com.govai.common.ErrorCode.NOT_FOUND, "面试记录不存在");
        }

        // 验证归属
        if (!record.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new BusinessException(com.govai.common.ErrorCode.FORBIDDEN, "无权访问该记录");
        }

        return Result.success(record);
    }

    @DeleteMapping("/records/{id}")
    @Operation(summary = "删除面试记录", description = "删除指定的面试记录（需验证归属）")
    public Result<Void> deleteRecord(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        log.info("删除面试记录: id={}, userId={}", id, userId);

        InterviewRecord record = interviewRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(com.govai.common.ErrorCode.NOT_FOUND, "面试记录不存在");
        }

        // 验证归属
        if (!record.getUserId().equals(userId) && !SecurityUtils.isAdmin()) {
            throw new BusinessException(com.govai.common.ErrorCode.FORBIDDEN, "无权删除该记录");
        }

        interviewRecordMapper.deleteById(id);
        log.info("面试记录已删除: id={}", id);
        return Result.success();
    }
}
