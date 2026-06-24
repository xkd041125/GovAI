package com.govai.controller;

import com.govai.common.Result;
import com.govai.entity.StudyPlan;
import com.govai.security.SecurityUtils;
import com.govai.service.StudyPlanService;
import com.govai.service.StudyPlanService.StudyStats;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/study-plans")
@Tag(name = "学习计划", description = "学习计划CRUD与统计")
public class StudyPlanController {

    @Autowired
    private StudyPlanService studyPlanService;

    @PostMapping
    @Operation(summary = "创建学习计划")
    public Result<StudyPlan> create(@Valid @RequestBody StudyPlan plan) {
        Long userId = SecurityUtils.getCurrentUserId();
        StudyPlan result = studyPlanService.create(plan, userId);
        return Result.success(result);
    }

    @PutMapping("/{id}")
    @Operation(summary = "更新学习计划")
    public Result<StudyPlan> update(@PathVariable Long id, @RequestBody StudyPlan plan) {
        Long userId = SecurityUtils.getCurrentUserId();
        StudyPlan result = studyPlanService.update(id, plan, userId);
        return Result.success(result);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "删除学习计划")
    public Result<Void> delete(@PathVariable Long id) {
        Long userId = SecurityUtils.getCurrentUserId();
        studyPlanService.delete(id, userId);
        return Result.success();
    }

    @GetMapping
    @Operation(summary = "获取指定日期计划（默认今天）")
    public Result<List<StudyPlan>> getByDate(@RequestParam(required = false) String date) {
        Long userId = SecurityUtils.getCurrentUserId();
        LocalDate planDate = (date != null) ? LocalDate.parse(date) : LocalDate.now();
        List<StudyPlan> plans = studyPlanService.getByDate(planDate, userId);
        return Result.success(plans);
    }

    @GetMapping("/week")
    @Operation(summary = "获取本周计划")
    public Result<List<StudyPlan>> getWeekPlans() {
        Long userId = SecurityUtils.getCurrentUserId();
        List<StudyPlan> plans = studyPlanService.getWeekPlans(userId);
        return Result.success(plans);
    }

    @PutMapping("/{id}/complete")
    @Operation(summary = "标记计划完成")
    public Result<StudyPlan> markComplete(@PathVariable Long id, @RequestBody(required = false) Map<String, String> body) {
        Long userId = SecurityUtils.getCurrentUserId();
        String actual = body != null ? body.get("actual") : null;
        StudyPlan result = studyPlanService.markComplete(id, userId, actual);
        return Result.success(result);
    }

    @GetMapping("/stats")
    @Operation(summary = "获取学习统计")
    public Result<StudyStats> getStats() {
        Long userId = SecurityUtils.getCurrentUserId();
        StudyStats stats = studyPlanService.getStats(userId);
        return Result.success(stats);
    }
}
