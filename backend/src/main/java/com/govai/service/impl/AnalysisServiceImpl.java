package com.govai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.govai.dto.response.AnalysisSummaryDTO;
import com.govai.dto.response.AnalysisSummaryDTO.CityHeatDTO;
import com.govai.dto.response.AnalysisSummaryDTO.TrendDTO;
import com.govai.entity.Position;
import com.govai.entity.PositionHistory;
import com.govai.mapper.PositionHistoryMapper;
import com.govai.mapper.PositionMapper;
import com.govai.service.AnalysisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AnalysisServiceImpl implements AnalysisService {

    @Autowired
    private PositionMapper positionMapper;

    @Autowired
    private PositionHistoryMapper positionHistoryMapper;

    @Override
    public AnalysisSummaryDTO getSummary() {
        log.info("开始计算分析概览数据");

        // 1. 获取所有历史数据
        List<PositionHistory> allHistories = positionHistoryMapper.selectList(null);

        // 按年份分组计算年度趋势
        Map<Integer, List<PositionHistory>> byYear = allHistories.stream()
                .collect(Collectors.groupingBy(PositionHistory::getYear));

        List<TrendDTO> trends = new ArrayList<>();
        for (Map.Entry<Integer, List<PositionHistory>> entry : byYear.entrySet()) {
            Integer year = entry.getKey();
            List<PositionHistory> list = entry.getValue();

            long positionCount = list.stream()
                    .map(PositionHistory::getPositionId)
                    .distinct()
                    .count();
            long recruitNum = list.stream()
                    .filter(ph -> ph.getRecruitNum() != null)
                    .mapToLong(PositionHistory::getRecruitNum)
                    .sum();
            long applyNum = list.stream()
                    .filter(ph -> ph.getApplyNum() != null)
                    .mapToLong(PositionHistory::getApplyNum)
                    .sum();
            double avgRatio = list.stream()
                    .filter(ph -> ph.getRatio() != null)
                    .mapToDouble(ph -> ph.getRatio().doubleValue())
                    .average()
                    .orElse(0.0);
            avgRatio = Math.round(avgRatio * 100.0) / 100.0;
            double avgEntryScore = list.stream()
                    .filter(ph -> ph.getEntryScore() != null)
                    .mapToDouble(ph -> ph.getEntryScore().doubleValue())
                    .average()
                    .orElse(0.0);
            avgEntryScore = Math.round(avgEntryScore * 100.0) / 100.0;

            trends.add(new TrendDTO(year, positionCount, recruitNum, applyNum, avgRatio, avgEntryScore));
        }

        // 按年份降序排列
        trends.sort((a, b) -> Integer.compare(b.getYear(), a.getYear()));

        // 2. 获取各城市热度（默认取最新年份）
        int latestYear = trends.stream()
                .mapToInt(TrendDTO::getYear)
                .max()
                .orElse(2026);
        List<CityHeatDTO> cityHeat = computeCityHeat(latestYear, allHistories);

        AnalysisSummaryDTO dto = new AnalysisSummaryDTO(trends, cityHeat);
        log.info("分析概览计算完成: years={}, cities={}", trends.size(), cityHeat.size());
        return dto;
    }

    @Override
    public List<CityHeatDTO> getCityHeat(Integer year) {
        List<PositionHistory> allHistories = positionHistoryMapper.selectList(
                new LambdaQueryWrapper<PositionHistory>()
                        .eq(PositionHistory::getYear, year)
        );
        return computeCityHeat(year, allHistories);
    }

    /**
     * 计算指定年份的城市热度数据
     */
    private List<CityHeatDTO> computeCityHeat(Integer year, List<PositionHistory> histories) {
        // 获取该年份的所有活跃岗位
        List<Position> positions = positionMapper.selectList(
                new LambdaQueryWrapper<Position>()
                        .eq(Position::getIsActive, 1)
                        .eq(Position::getYear, year)
        );

        if (positions.isEmpty()) {
            log.warn("未找到 {} 年的岗位数据", year);
            return Collections.emptyList();
        }

        // 构建 positionId -> PositionHistory 映射（同一position_id可能有多个记录，取最新）
        Map<Long, PositionHistory> historyMap = histories.stream()
                .collect(Collectors.toMap(
                        PositionHistory::getPositionId,
                        Function.identity(),
                        (a, b) -> a.getYear() >= b.getYear() ? a : b
                ));

        // 按城市分组
        Map<String, List<Position>> byCity = positions.stream()
                .collect(Collectors.groupingBy(Position::getCity));

        List<CityHeatDTO> result = new ArrayList<>();
        for (Map.Entry<String, List<Position>> entry : byCity.entrySet()) {
            String city = entry.getKey();
            List<Position> cityPositions = entry.getValue();

            long positionCount = cityPositions.size();
            long recruitNum = cityPositions.stream()
                    .filter(p -> historyMap.containsKey(p.getId()))
                    .mapToLong(p -> {
                        PositionHistory ph = historyMap.get(p.getId());
                        return ph.getRecruitNum() != null ? ph.getRecruitNum() : 0;
                    })
                    .sum();

            double avgRatio = cityPositions.stream()
                    .filter(p -> historyMap.containsKey(p.getId())
                            && historyMap.get(p.getId()).getRatio() != null)
                    .mapToDouble(p -> historyMap.get(p.getId()).getRatio().doubleValue())
                    .average()
                    .orElse(0.0);
            avgRatio = Math.round(avgRatio * 100.0) / 100.0;

            double avgEntryScore = cityPositions.stream()
                    .filter(p -> historyMap.containsKey(p.getId())
                            && historyMap.get(p.getId()).getEntryScore() != null)
                    .mapToDouble(p -> historyMap.get(p.getId()).getEntryScore().doubleValue())
                    .average()
                    .orElse(0.0);
            avgEntryScore = Math.round(avgEntryScore * 100.0) / 100.0;

            result.add(new CityHeatDTO(city, positionCount, recruitNum, avgRatio, avgEntryScore));
        }

        // 按岗位数量降序排列
        result.sort((a, b) -> Long.compare(b.getPositionCount(), a.getPositionCount()));
        return result;
    }
}
