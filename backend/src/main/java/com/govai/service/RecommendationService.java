package com.govai.service;

import com.govai.dto.request.RecommendRequest;
import com.govai.dto.response.RecommendResultDTO;

public interface RecommendationService {

    /**
     * 两阶段岗位推荐
     *
     * @param req    推荐请求（含用户画像信息）
     * @param userId 当前登录用户ID，未登录时为null
     * @return 推荐结果
     */
    RecommendResultDTO recommend(RecommendRequest req, Long userId);
}
