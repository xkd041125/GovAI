package com.govai.service.impl;

import com.govai.dto.response.AnalysisSummaryDTO;
import com.govai.dto.response.AnalysisSummaryDTO.CityHeatDTO;
import com.govai.dto.response.AnalysisSummaryDTO.TrendDTO;
import com.govai.mapper.PositionHistoryMapper;
import com.govai.service.AnalysisService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class AnalysisServiceImpl implements AnalysisService {

    private final PositionHistoryMapper positionHistoryMapper;

    public AnalysisServiceImpl(PositionHistoryMapper positionHistoryMapper) {
        this.positionHistoryMapper = positionHistoryMapper;
    }

    @Override
    @org.springframework.cache.annotation.Cacheable(value = "analysis", key = "'summary'")
    public AnalysisSummaryDTO getSummary() {
        log.info("开始计算分析概览数据（缓存未命中）");

        // SQL 级别聚合 — 不再加载全表到内存
        List<Map<String, Object>> yearlyData = positionHistoryMapper.selectYearlyAggregation();
        List<TrendDTO> trends = new ArrayList<>();

        for (Map<String, Object> row : yearlyData) {
            int year = ((Number) row.get("year")).intValue();
            long positionCount = ((Number) row.get("position_count")).longValue();
            long recruitNum = row.get("total_recruit") != null
                    ? ((Number) row.get("total_recruit")).longValue() : 0;
            long applyNum = row.get("total_apply") != null
                    ? ((Number) row.get("total_apply")).longValue() : 0;
            double avgRatio = row.get("avg_ratio") != null
                    ? Math.round(((Number) row.get("avg_ratio")).doubleValue() * 100.0) / 100.0 : 0.0;
            double avgEntryScore = row.get("avg_entry_score") != null
                    ? Math.round(((Number) row.get("avg_entry_score")).doubleValue() * 100.0) / 100.0 : 0.0;

            trends.add(new TrendDTO(year, positionCount, recruitNum, applyNum, avgRatio, avgEntryScore));
        }

        // 获取最新年份的城市热度
        int latestYear = trends.stream()
                .mapToInt(TrendDTO::getYear)
                .max()
                .orElse(2026);
        List<CityHeatDTO> cityHeat = computeCityHeatSQL(latestYear);

        AnalysisSummaryDTO dto = new AnalysisSummaryDTO(trends, cityHeat);
        log.info("分析概览计算完成: years={}, cities={}", trends.size(), cityHeat.size());
        return dto;
    }

    @Override
    @org.springframework.cache.annotation.Cacheable(value = "analysis", key = "'cityHeat_' + #year")
    public List<CityHeatDTO> getCityHeat(Integer year) {
        return computeCityHeatSQL(year);
    }

    /**
     * SQL 级别城市热度聚合
     */
    private List<CityHeatDTO> computeCityHeatSQL(Integer year) {
        List<Map<String, Object>> rows = positionHistoryMapper.selectCityHeatByYear(year);
        List<CityHeatDTO> result = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            String city = (String) row.get("city");
            long positionCount = ((Number) row.get("position_count")).longValue();
            long recruitNum = row.get("total_recruit") != null
                    ? ((Number) row.get("total_recruit")).longValue() : 0;
            double avgRatio = row.get("avg_ratio") != null
                    ? Math.round(((Number) row.get("avg_ratio")).doubleValue() * 100.0) / 100.0 : 0.0;
            double avgEntryScore = row.get("avg_entry_score") != null
                    ? Math.round(((Number) row.get("avg_entry_score")).doubleValue() * 100.0) / 100.0 : 0.0;

            result.add(new CityHeatDTO(city, positionCount, recruitNum, avgRatio, avgEntryScore));
        }

        return result;
    }
}
