package com.govai.service;

import com.govai.common.PageResult;
import com.govai.dto.request.PracticeSubmitRequest;
import com.govai.dto.response.PracticeStatsDTO;
import com.govai.dto.response.SubmitResultDTO;
import com.govai.dto.response.WrongQuestionVO;
import com.govai.entity.Question;

public interface PracticeService {

    /**
     * 分页获取题目
     *
     * @param type       题型（可选）
     * @param difficulty 难度（可选）
     * @param page       页码
     * @param size       每页条数
     */
    PageResult<Question> getQuestions(String type, Integer difficulty, Long page, Long size);

    /**
     * 提交答案
     */
    SubmitResultDTO submitAnswer(Long userId, PracticeSubmitRequest req);

    /**
     * 分页获取错题列表
     */
    PageResult<WrongQuestionVO> getWrongQuestions(Long userId, Long page, Long size);

    /**
     * 重做错题
     */
    SubmitResultDTO redoWrongQuestion(Long userId, Long wrongId, String answer);

    /**
     * 获取刷题统计
     */
    PracticeStatsDTO getStats(Long userId);
}
