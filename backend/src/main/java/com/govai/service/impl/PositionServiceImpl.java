package com.govai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.govai.common.ErrorCode;
import com.govai.common.PageResult;
import com.govai.dto.request.PositionQueryRequest;
import com.govai.dto.response.PredictionDTO;
import com.govai.entity.Position;
import com.govai.entity.PositionHistory;
import com.govai.exception.BusinessException;
import com.govai.mapper.PositionHistoryMapper;
import com.govai.mapper.PositionMapper;
import com.govai.service.PositionService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class PositionServiceImpl implements PositionService {

    @Autowired
    private PositionMapper positionMapper;

    @Autowired
    private PositionHistoryMapper positionHistoryMapper;

    @Override
    public PageResult<Position> queryPositions(PositionQueryRequest req) {
        Page<Position> page = new Page<>(req.getPage(), req.getSize());

        LambdaQueryWrapper<Position> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Position::getIsActive, 1);

        if (req.getCity() != null && !req.getCity().isBlank()) {
            wrapper.like(Position::getCity, req.getCity());
        }
        if (req.getKeyword() != null && !req.getKeyword().isBlank()) {
            wrapper.and(w -> w.like(Position::getPositionName, req.getKeyword())
                    .or().like(Position::getDepartment, req.getKeyword())
                    .or().like(Position::getDescription, req.getKeyword()));
        }
        if (req.getEducation() != null && !req.getEducation().isBlank()) {
            wrapper.like(Position::getEducationRequirement, req.getEducation());
        }
        if (req.getCategory() != null && !req.getCategory().isBlank()) {
            wrapper.like(Position::getCategory, req.getCategory());
        }
        if (req.getYear() != null && !req.getYear().isBlank()) {
            wrapper.eq(Position::getYear, Integer.parseInt(req.getYear()));
        }

        wrapper.orderByDesc(Position::getYear);

        Page<Position> result = positionMapper.selectPage(page, wrapper);
        return PageResult.of(result.getRecords(), result.getTotal(), result.getCurrent(), result.getSize());
    }

    @Override
    public Position getById(Long id) {
        Position position = positionMapper.selectById(id);
        if (position == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        return position;
    }

    @Override
    public List<PositionHistory> getHistory(Long positionId) {
        return positionHistoryMapper.selectByPositionId(positionId);
    }

    @Override
    @org.springframework.cache.annotation.Cacheable(value = "analysis", key = "'prediction_' + #positionId")
    public PredictionDTO predict(Long positionId) {
        Position position = positionMapper.selectById(positionId);
        if (position == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }

        List<PositionHistory> historyList = positionHistoryMapper.selectByPositionId(positionId);

        int predictedApplyNum;
        double predictedRatio;
        String level;
        String advice;

        if (historyList.size() >= 3) {
            // 使用简单线性回归预测
            // 对历史数据按年份升序排列
            List<PositionHistory> sorted = historyList.stream()
                    .sorted(Comparator.comparing(PositionHistory::getYear))
                    .collect(Collectors.toList());

            int n = sorted.size();
            double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;

            for (int i = 0; i < n; i++) {
                double x = i + 1; // 1, 2, 3, ...
                double y = sorted.get(i).getApplyNum();
                sumX += x;
                sumY += y;
                sumXY += x * y;
                sumX2 += x * x;
            }

            // 斜率 b = (n*sumXY - sumX*sumY) / (n*sumX2 - sumX*sumX)
            double slope = (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);
            // 截距 a = (sumY - b*sumX) / n
            double intercept = (sumY - slope * sumX) / n;

            // 预测下一期 (i = n+1)
            double nextX = n + 1;
            predictedApplyNum = (int) Math.round(slope * nextX + intercept);
            if (predictedApplyNum < 0) {
                predictedApplyNum = 0;
            }

            // 根据最新年份的ratio和预测人数估算新ratio
            PositionHistory latest = sorted.get(n - 1);
            if (latest.getRecruitNum() != null && latest.getRecruitNum() > 0) {
                predictedRatio = (double) predictedApplyNum / latest.getRecruitNum();
                predictedRatio = Math.round(predictedRatio * 100.0) / 100.0;
            } else {
                predictedRatio = latest.getRatio() != null ? latest.getRatio().doubleValue() : 50.0;
            }
        } else {
            // 数据不足，使用规则模型
            int baseRecruit = position.getRecruitNum() != null ? position.getRecruitNum() : 1;
            if (historyList.size() == 2) {
                // 用最近两年的平均增长
                PositionHistory h1 = historyList.get(0);
                PositionHistory h2 = historyList.get(1);
                double avgApply = (h1.getApplyNum() + h2.getApplyNum()) / 2.0;
                double growthRate = h2.getApplyNum() > 0
                        ? (double) (h1.getApplyNum() - h2.getApplyNum()) / h2.getApplyNum()
                        : 0.15;
                predictedApplyNum = (int) Math.round(avgApply * (1 + Math.max(growthRate, 0)));
                if (historyList.stream().anyMatch(h -> h.getRatio() != null)) {
                    double avgRatio = historyList.stream()
                            .filter(h -> h.getRatio() != null)
                            .mapToDouble(h -> h.getRatio().doubleValue())
                            .average().orElse(50.0);
                    predictedRatio = avgRatio;
                } else {
                    predictedRatio = (double) predictedApplyNum / baseRecruit;
                    predictedRatio = Math.round(predictedRatio * 100.0) / 100.0;
                }
            } else if (historyList.size() == 1) {
                // 只有一年数据，按招募人数估算
                PositionHistory h = historyList.get(0);
                predictedApplyNum = (int) Math.round(h.getApplyNum() * 1.1);
                predictedRatio = h.getRatio() != null
                        ? h.getRatio().doubleValue()
                        : (double) predictedApplyNum / baseRecruit;
                predictedRatio = Math.round(predictedRatio * 100.0) / 100.0;
            } else {
                // 无历史数据，保守估算
                predictedApplyNum = baseRecruit * 15;
                predictedRatio = 15.0;
            }
        }

        // 根据预测竞争比确定竞争等级和建议
        if (predictedRatio <= 30) {
            level = "低";
            advice = "竞争压力较小，建议优先考虑该岗位。";
        } else if (predictedRatio <= 60) {
            level = "中等";
            advice = "竞争适中，需认真备考提升竞争力。";
        } else if (predictedRatio <= 100) {
            level = "较高";
            advice = "竞争较激烈，建议系统复习并关注其他备选岗位。";
        } else {
            level = "极高";
            advice = "竞争非常激烈，建议作为冲刺目标，同时准备备选方案。";
        }

        log.info("岗位预测完成: positionId={}, predictedApplyNum={}, predictedRatio={}, level={}",
                positionId, predictedApplyNum, predictedRatio, level);

        return PredictionDTO.builder()
                .positionId(positionId)
                .positionName(position.getPositionName())
                .predictedApplyNum(predictedApplyNum)
                .predictedRatio(predictedRatio)
                .level(level)
                .advice(advice)
                .build();
    }
}
