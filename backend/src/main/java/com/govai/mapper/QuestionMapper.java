package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.Question;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface QuestionMapper extends BaseMapper<Question> {

    /** 随机获取题目（通过ID子查询避免全表ORDER BY RAND()） */
    @Select("SELECT q.* FROM question q " +
            "JOIN (SELECT id FROM question WHERE is_active = 1 AND type = #{type} ORDER BY RAND() LIMIT #{limit}) tmp " +
            "ON q.id = tmp.id")
    List<Question> selectByTypeRandom(@Param("type") String type, @Param("limit") int limit);
}
