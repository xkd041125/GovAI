package com.govai.controller;

import com.govai.common.PageResult;
import com.govai.common.Result;
import com.govai.dto.request.PositionQueryRequest;
import com.govai.dto.response.AnalysisSummaryDTO;
import com.govai.dto.response.AnalysisSummaryDTO.CityHeatDTO;
import com.govai.dto.response.PredictionDTO;
import com.govai.entity.Position;
import com.govai.entity.PositionHistory;
import com.govai.service.AnalysisService;
import com.govai.service.PositionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/positions")
@Tag(name = "岗位管理")
public class PositionController {

    @Autowired
    private PositionService positionService;

    @Autowired
    private AnalysisService analysisService;

    @GetMapping
    @Operation(summary = "分页查询岗位列表")
    public Result<PageResult<Position>> queryPositions(@Valid PositionQueryRequest req) {
        PageResult<Position> result = positionService.queryPositions(req);
        return Result.success(result);
    }

    @GetMapping("/{id}")
    @Operation(summary = "获取岗位详情（含历史数据）")
    public Result<Map<String, Object>> getById(@PathVariable Long id) {
        Position position = positionService.getById(id);
        List<PositionHistory> history = positionService.getHistory(id);
        Map<String, Object> data = new HashMap<>();
        data.put("position", position);
        data.put("history", history);
        return Result.success(data);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "获取岗位历史数据")
    public Result<List<PositionHistory>> getHistory(@PathVariable Long id) {
        return Result.success(positionService.getHistory(id));
    }

    @GetMapping("/analysis/summary")
    @Operation(summary = "获取分析概览（年度趋势+城市热度）")
    public Result<AnalysisSummaryDTO> getSummary() {
        AnalysisSummaryDTO summary = analysisService.getSummary();
        return Result.success(summary);
    }

    @GetMapping("/analysis/cities")
    @Operation(summary = "获取指定年份各城市热度数据")
    public Result<List<CityHeatDTO>> getCityHeat(
            @RequestParam(name = "year", defaultValue = "2026") Integer year) {
        List<CityHeatDTO> cities = analysisService.getCityHeat(year);
        return Result.success(cities);
    }

    @GetMapping("/{id}/prediction")
    @Operation(summary = "预测岗位竞争趋势")
    public Result<PredictionDTO> predict(@PathVariable Long id) {
        PredictionDTO prediction = positionService.predict(id);
        return Result.success(prediction);
    }
}
