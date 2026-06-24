package com.govai.service;

import com.govai.entity.StudyPlan;

import java.time.LocalDate;
import java.util.List;

public interface StudyPlanService {

    /** 创建学习计划 */
    StudyPlan create(StudyPlan plan, Long userId);

    /** 更新学习计划 */
    StudyPlan update(Long id, StudyPlan plan, Long userId);

    /** 删除学习计划 */
    void delete(Long id, Long userId);

    /** 获取指定日期的计划列表 */
    List<StudyPlan> getByDate(LocalDate date, Long userId);

    /** 获取本周计划 */
    List<StudyPlan> getWeekPlans(Long userId);

    /** 标记计划完成 */
    StudyPlan markComplete(Long id, Long userId, String actual);

    /** 获取统计信息 */
    StudyStats getStats(Long userId);

    /** 统计DTO */
    record StudyStats(
        long totalPlans,
        long completedPlans,
        long pendingPlans,
        double completionRate,
        long streakDays
    ) {}
}
