package com.govai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.govai.common.ErrorCode;
import com.govai.entity.StudyPlan;
import com.govai.exception.BusinessException;
import com.govai.mapper.StudyPlanMapper;
import com.govai.service.StudyPlanService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

@Slf4j
@Service
public class StudyPlanServiceImpl implements StudyPlanService {

    @Autowired
    private StudyPlanMapper studyPlanMapper;

    @Override
    @Transactional
    public StudyPlan create(StudyPlan plan, Long userId) {
        plan.setUserId(userId);
        plan.setStatus("PENDING");
        plan.setCreateTime(LocalDateTime.now());
        plan.setUpdateTime(LocalDateTime.now());
        if (plan.getPlanDate() == null) {
            plan.setPlanDate(LocalDate.now());
        }
        studyPlanMapper.insert(plan);
        log.info("学习计划已创建: userId={}, id={}, title={}", userId, plan.getId(), plan.getTitle());
        return plan;
    }

    @Override
    @Transactional
    public StudyPlan update(Long id, StudyPlan plan, Long userId) {
        StudyPlan existing = studyPlanMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "学习计划不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权修改该计划");
        }

        plan.setId(id);
        plan.setUserId(userId);
        plan.setUpdateTime(LocalDateTime.now());
        studyPlanMapper.updateById(plan);
        log.info("学习计划已更新: id={}", id);
        return studyPlanMapper.selectById(id);
    }

    @Override
    @Transactional
    public void delete(Long id, Long userId) {
        StudyPlan existing = studyPlanMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "学习计划不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权删除该计划");
        }
        studyPlanMapper.deleteById(id);
        log.info("学习计划已删除: id={}", id);
    }

    @Override
    public List<StudyPlan> getByDate(LocalDate date, Long userId) {
        return studyPlanMapper.selectList(
                new LambdaQueryWrapper<StudyPlan>()
                        .eq(StudyPlan::getUserId, userId)
                        .eq(StudyPlan::getPlanDate, date)
                        .orderByDesc(StudyPlan::getCreateTime)
        );
    }

    @Override
    public List<StudyPlan> getWeekPlans(Long userId) {
        LocalDate today = LocalDate.now();
        LocalDate monday = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate sunday = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY));

        return studyPlanMapper.selectList(
                new LambdaQueryWrapper<StudyPlan>()
                        .eq(StudyPlan::getUserId, userId)
                        .between(StudyPlan::getPlanDate, monday, sunday)
                        .orderByAsc(StudyPlan::getPlanDate)
                        .orderByDesc(StudyPlan::getCreateTime)
        );
    }

    @Override
    @Transactional
    public StudyPlan markComplete(Long id, Long userId, String actual) {
        StudyPlan existing = studyPlanMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "学习计划不存在");
        }
        if (!existing.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "无权操作该计划");
        }

        existing.setStatus("COMPLETED");
        if (actual != null && !actual.isEmpty()) {
            existing.setActual(actual);
        }
        existing.setUpdateTime(LocalDateTime.now());
        studyPlanMapper.updateById(existing);
        log.info("学习计划已完成: id={}", id);
        return existing;
    }

    @Override
    public StudyStats getStats(Long userId) {
        List<StudyPlan> allPlans = studyPlanMapper.selectList(
                new LambdaQueryWrapper<StudyPlan>()
                        .eq(StudyPlan::getUserId, userId)
        );

        long total = allPlans.size();
        long completed = allPlans.stream()
                .filter(p -> "COMPLETED".equals(p.getStatus()))
                .count();
        long pending = total - completed;
        double rate = total > 0 ? Math.round((double) completed / total * 1000.0) / 10.0 : 0;

        // 计算连续打卡天数
        long streak = computeStreak(allPlans);

        return new StudyStats(total, completed, pending, rate, streak);
    }

    /**
     * 计算连续打卡天数
     */
    private long computeStreak(List<StudyPlan> allPlans) {
        LocalDate today = LocalDate.now();
        long streak = 0;

        for (int i = 0; i < 365; i++) {
            LocalDate date = today.minusDays(i);
            boolean hasCompleted = allPlans.stream()
                    .anyMatch(p -> "COMPLETED".equals(p.getStatus())
                            && date.equals(p.getPlanDate()));
            if (hasCompleted) {
                streak++;
            } else {
                break; // 任何未完成的日子（包括今天）都中断连续天数
            }
        }
        return streak;
    }
}
