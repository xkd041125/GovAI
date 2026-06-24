package com.govai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.govai.common.ErrorCode;
import com.govai.common.PageResult;
import com.govai.dto.request.PracticeSubmitRequest;
import com.govai.dto.response.PracticeStatsDTO;
import com.govai.dto.response.PracticeStatsDTO.TypeStatsDTO;
import com.govai.dto.response.SubmitResultDTO;
import com.govai.dto.response.WrongQuestionVO;
import com.govai.entity.Question;
import com.govai.entity.WrongQuestion;
import com.govai.exception.BusinessException;
import com.govai.mapper.QuestionMapper;
import com.govai.mapper.WrongQuestionMapper;
import com.govai.service.PracticeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PracticeServiceImpl implements PracticeService {

    private final QuestionMapper questionMapper;
    private final WrongQuestionMapper wrongQuestionMapper;

    public PracticeServiceImpl(QuestionMapper questionMapper, WrongQuestionMapper wrongQuestionMapper) {
        this.questionMapper = questionMapper;
        this.wrongQuestionMapper = wrongQuestionMapper;
    }

    @Override
    public PageResult<Question> getQuestions(String type, Integer difficulty, Long page, Long size) {
        Page<Question> p = new Page<>(page, size);

        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Question::getIsActive, 1);

        if (type != null && !type.isBlank()) {
            wrapper.eq(Question::getType, type);
        }
        if (difficulty != null) {
            wrapper.eq(Question::getDifficulty, difficulty);
        }

        wrapper.orderByDesc(Question::getCreateTime);

        Page<Question> result = questionMapper.selectPage(p, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SubmitResultDTO submitAnswer(Long userId, PracticeSubmitRequest req) {
        // 查询题目
        Question question = questionMapper.selectById(req.getQuestionId());
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在");
        }

        // 对比答案
        boolean correct = question.getAnswer() != null
                && question.getAnswer().trim().equalsIgnoreCase(req.getAnswer().trim());

        // 如果用户已登录，记录错题
        if (userId != null) {
            recordWrongQuestion(userId, req.getQuestionId(), correct);
        }

        String message = correct ? "回答正确！" : "回答错误，正确答案是：" + question.getAnswer();

        log.info("答题提交: userId={}, questionId={}, correct={}", userId, req.getQuestionId(), correct);

        return SubmitResultDTO.builder()
                .correct(correct)
                .answer(question.getAnswer())
                .analysis(question.getAnalysis())
                .message(message)
                .build();
    }

    @Override
    public PageResult<WrongQuestionVO> getWrongQuestions(Long userId, Long page, Long size) {
        Page<WrongQuestion> p = new Page<>(page, size);

        LambdaQueryWrapper<WrongQuestion> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WrongQuestion::getUserId, userId)
                .orderByDesc(WrongQuestion::getLastWrongTime);

        Page<WrongQuestion> result = wrongQuestionMapper.selectPage(p, wrapper);

        // 批量查询所有关联题目，避免 N+1 问题
        List<Long> questionIds = result.getRecords().stream()
                .map(WrongQuestion::getQuestionId)
                .collect(Collectors.toList());
        Map<Long, Question> questionMap = questionIds.isEmpty() ? Collections.emptyMap()
                : questionMapper.selectBatchIds(questionIds).stream()
                        .collect(Collectors.toMap(Question::getId, Function.identity()));

        // 转换为VO，并补齐题目详情
        List<WrongQuestionVO> voList = result.getRecords().stream()
                .map(wq -> {
                    WrongQuestionVO vo = new WrongQuestionVO();
                    BeanUtils.copyProperties(wq, vo);
                    vo.setQuestion(questionMap.get(wq.getQuestionId()));
                    return vo;
                })
                .collect(Collectors.toList());

        return PageResult.of(voList, result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SubmitResultDTO redoWrongQuestion(Long userId, Long wrongId, String answer) {
        // 查询错题记录
        WrongQuestion wq = wrongQuestionMapper.selectById(wrongId);
        if (wq == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "错题记录不存在");
        }
        if (!wq.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作该错题记录");
        }

        // 查询对应题目
        Question question = questionMapper.selectById(wq.getQuestionId());
        if (question == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "原题目已不存在");
        }

        // 判断答案
        boolean correct = question.getAnswer() != null
                && question.getAnswer().trim().equalsIgnoreCase(answer.trim());

        if (correct) {
            wq.setCorrectCount(wq.getCorrectCount() + 1);
            wq.setLastCorrectTime(LocalDateTime.now());
            // 如果正确次数>=3且错误次数<=1，视为已掌握，删除记录
            if (wq.getCorrectCount() >= 3 && wq.getWrongCount() <= 1) {
                wrongQuestionMapper.deleteById(wq.getId());
                log.info("错题已掌握，自动删除记录: wrongId={}", wrongId);
            } else {
                wq.setUpdateTime(LocalDateTime.now());
                wrongQuestionMapper.updateById(wq);
            }
        } else {
            wq.setWrongCount(wq.getWrongCount() + 1);
            wq.setLastWrongTime(LocalDateTime.now());
            wq.setUpdateTime(LocalDateTime.now());
            wrongQuestionMapper.updateById(wq);
        }

        String message = correct ? "回答正确！" : "回答错误，正确答案是：" + question.getAnswer();

        log.info("错题重做: userId={}, wrongId={}, correct={}", userId, wrongId, correct);

        return SubmitResultDTO.builder()
                .correct(correct)
                .answer(question.getAnswer())
                .analysis(question.getAnalysis())
                .message(message)
                .build();
    }

    @Override
    public PracticeStatsDTO getStats(Long userId) {
        // 查询该用户的所有错题记录
        List<WrongQuestion> wrongQuestions = wrongQuestionMapper.selectByUserId(userId);

        // 按题型统计
        // 需要关联题目表获取type信息
        List<Long> questionIds = wrongQuestions.stream()
                .map(WrongQuestion::getQuestionId)
                .collect(Collectors.toList());

        long totalQuestions;
        long totalCorrect;
        double correctRate;

        if (questionIds.isEmpty()) {
            totalQuestions = 0;
            totalCorrect = 0;
            correctRate = 0.0;
        } else {
            totalQuestions = questionIds.size();
            totalCorrect = wrongQuestions.stream()
                    .filter(wq -> wq.getCorrectCount() != null && wq.getCorrectCount() > 0)
                    .count();
            correctRate = Math.round((double) totalCorrect / totalQuestions * 10000.0) / 100.0;
        }

        // 批量查询题目类型，避免 N+1 问题
        Map<Long, Question> questionMap = questionIds.isEmpty() ? Collections.emptyMap()
                : questionMapper.selectBatchIds(questionIds).stream()
                        .collect(Collectors.toMap(Question::getId, Function.identity()));

        // 按题型分组统计
        List<TypeStatsDTO> byType = wrongQuestions.stream()
                .collect(Collectors.groupingBy(wq -> {
                    Question q = questionMap.get(wq.getQuestionId());
                    return q != null ? q.getType() : "未知";
                }))
                .entrySet().stream()
                .map(entry -> {
                    String type = entry.getKey();
                    List<WrongQuestion> list = entry.getValue();
                    long count = list.size();
                    long correctCount = list.stream()
                            .filter(wq -> wq.getCorrectCount() != null && wq.getCorrectCount() > 0)
                            .count();
                    double typeCorrectRate = count > 0
                            ? Math.round((double) correctCount / count * 10000.0) / 100.0
                            : 0.0;
                    return new TypeStatsDTO(type, count, correctCount, typeCorrectRate);
                })
                .collect(Collectors.toList());

        log.info("刷题统计: userId={}, totalQuestions={}, correctRate={}%", userId, totalQuestions, correctRate);

        return PracticeStatsDTO.builder()
                .totalQuestions(totalQuestions)
                .correctRate(correctRate)
                .byType(byType)
                .build();
    }

    /**
     * 记录错题（UPSERT逻辑）
     */
    private void recordWrongQuestion(Long userId, Long questionId, boolean correct) {
        // 查询是否已有记录
        WrongQuestion existing = wrongQuestionMapper.selectOne(
                new LambdaQueryWrapper<WrongQuestion>()
                        .eq(WrongQuestion::getUserId, userId)
                        .eq(WrongQuestion::getQuestionId, questionId)
        );

        if (correct) {
            if (existing != null) {
                existing.setCorrectCount(existing.getCorrectCount() + 1);
                existing.setLastCorrectTime(LocalDateTime.now());
                existing.setUpdateTime(LocalDateTime.now());
                // 正确次数>=3且错误次数<=1，视为已掌握
                if (existing.getCorrectCount() >= 3 && existing.getWrongCount() <= 1) {
                    wrongQuestionMapper.deleteById(existing.getId());
                    log.info("错题已掌握，自动删除记录: questionId={}", questionId);
                } else {
                    wrongQuestionMapper.updateById(existing);
                }
            }
            // 没有记录则无需操作
        } else {
            if (existing == null) {
                // 新建错题记录
                WrongQuestion wq = new WrongQuestion();
                wq.setUserId(userId);
                wq.setQuestionId(questionId);
                wq.setWrongCount(1);
                wq.setCorrectCount(0);
                wq.setLastWrongTime(LocalDateTime.now());
                wq.setCreateTime(LocalDateTime.now());
                wq.setUpdateTime(LocalDateTime.now());
                wrongQuestionMapper.insert(wq);
            } else {
                // 更新错误次数
                existing.setWrongCount(existing.getWrongCount() + 1);
                existing.setLastWrongTime(LocalDateTime.now());
                existing.setUpdateTime(LocalDateTime.now());
                wrongQuestionMapper.updateById(existing);
            }
        }
    }
}
