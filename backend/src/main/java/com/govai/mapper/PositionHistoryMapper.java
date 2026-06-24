package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.PositionHistory;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface PositionHistoryMapper extends BaseMapper<PositionHistory> {

    @Select("SELECT * FROM position_history WHERE position_id = #{positionId} ORDER BY year DESC")
    List<PositionHistory> selectByPositionId(Long positionId);

    /** SQL级别年度聚合 — 避免全表加载到内存 */
    @Select("SELECT ph.year, COUNT(DISTINCT ph.position_id) AS position_count, " +
            "SUM(ph.recruit_num) AS total_recruit, SUM(ph.apply_num) AS total_apply, " +
            "AVG(ph.ratio) AS avg_ratio, AVG(ph.entry_score) AS avg_entry_score " +
            "FROM position_history ph " +
            "GROUP BY ph.year ORDER BY ph.year DESC")
    List<Map<String, Object>> selectYearlyAggregation();

    /** SQL级别城市热度聚合 */
    @Select("SELECT p.city, COUNT(DISTINCT p.id) AS position_count, " +
            "SUM(ph.recruit_num) AS total_recruit, " +
            "AVG(ph.ratio) AS avg_ratio, AVG(ph.entry_score) AS avg_entry_score " +
            "FROM position p " +
            "LEFT JOIN position_history ph ON p.id = ph.position_id AND ph.year = #{year} " +
            "WHERE p.is_active = 1 AND p.year = #{year} " +
            "GROUP BY p.city ORDER BY position_count DESC")
    List<Map<String, Object>> selectCityHeatByYear(Integer year);
}
