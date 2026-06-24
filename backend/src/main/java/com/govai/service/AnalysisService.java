package com.govai.service;

import com.govai.dto.response.AnalysisSummaryDTO;
import com.govai.dto.response.AnalysisSummaryDTO.CityHeatDTO;

import java.util.List;

public interface AnalysisService {

    /**
     * 获取分析概览（年度趋势+城市热度）
     */
    AnalysisSummaryDTO getSummary();

    /**
     * 获取指定年份各城市热度数据
     */
    List<CityHeatDTO> getCityHeat(Integer year);
}
