package com.govai.controller;

import com.govai.common.ErrorCode;
import com.govai.common.PageResult;
import com.govai.common.Result;
import com.govai.dto.response.SubmitResultDTO;
import com.govai.dto.response.WrongQuestionVO;
import com.govai.entity.WrongQuestion;
import com.govai.exception.BusinessException;
import com.govai.mapper.WrongQuestionMapper;
import com.govai.security.SecurityUtils;
import com.govai.service.PracticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/wrong-questions")
@Tag(name = "错题管理")
public class WrongQuestionController {

    private final PracticeService practiceService;
    private final WrongQuestionMapper wrongQuestionMapper;

    public WrongQuestionController(PracticeService practiceService, WrongQuestionMapper wrongQuestionMapper) {
        this.practiceService = practiceService;
        this.wrongQuestionMapper = wrongQuestionMapper;
    }

    @GetMapping
    @Operation(summary = "分页获取错题列表")
    public Result<PageResult<WrongQuestionVO>> getWrongQuestions(
            @RequestParam(name = "page", defaultValue = "1") Long page,
            @RequestParam(name = "size", defaultValue = "10") Long size) {
        Long userId = SecurityUtils.getCurrentUserId();
        PageResult<WrongQuestionVO> result = practiceService.getWrongQuestions(userId, page, size);
        return Result.success(result);
    }

    @PostMapping("/{id}/redo")
    @Operation(summary = "重做错题")
    public Result<SubmitResultDTO> redoWrongQuestion(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        Long userId = SecurityUtils.getCurrentUserId();
        String answer = body.get("answer");
        SubmitResultDTO result = practiceService.redoWrongQuestion(userId, id, answer);
        return Result.success(result);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除错题记录")
    public Result<Void> deleteWrongQuestion(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        WrongQuestion wq = wrongQuestionMapper.selectById(id);
        if (wq == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "错题记录不存在");
        }
        if (!wq.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权删除该错题记录");
        }
        wrongQuestionMapper.deleteById(id);
        log.info("错题记录已删除: wrongId={}, userId={}", id, userId);
        return Result.success();
    }
}
