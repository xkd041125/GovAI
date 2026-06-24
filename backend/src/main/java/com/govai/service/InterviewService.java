package com.govai.service;

import com.govai.dto.request.InterviewEvaluateRequest;
import com.govai.dto.request.InterviewFollowupRequest;
import com.govai.dto.response.FollowUpDTO;
import com.govai.dto.response.InterviewQuestionDTO;
import com.govai.dto.response.InterviewResultDTO;

public interface InterviewService {

    /**
     * 根据岗位类别生成结构化面试题
     *
     * @param positionCategory 岗位类别
     * @return 面试题目及提示
     */
    InterviewQuestionDTO generateQuestion(String positionCategory);

    /**
     * 评估面试回答并评分
     *
     * @param req 评估请求
     * @return 评分结果
     */
    InterviewResultDTO evaluate(InterviewEvaluateRequest req);

    /**
     * 生成追问问题
     *
     * @param req 追问请求
     * @return 追问问题
     */
    FollowUpDTO generateFollowup(InterviewFollowupRequest req);
}
