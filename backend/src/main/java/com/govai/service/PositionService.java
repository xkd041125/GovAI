package com.govai.service;

import com.govai.common.PageResult;
import com.govai.dto.request.PositionQueryRequest;
import com.govai.dto.response.PredictionDTO;
import com.govai.entity.Position;
import com.govai.entity.PositionHistory;

import java.util.List;

public interface PositionService {

    /**
     * 分页查询岗位列表
     */
    PageResult<Position> queryPositions(PositionQueryRequest req);

    /**
     * 根据ID查询岗位详情
     */
    Position getById(Long id);

    /**
     * 获取岗位历史数据
     */
    List<PositionHistory> getHistory(Long positionId);

    /**
     * 预测岗位竞争趋势
     */
    PredictionDTO predict(Long positionId);
}
