package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.InterviewRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface InterviewRecordMapper extends BaseMapper<InterviewRecord> {

    @Select("SELECT * FROM interview_record WHERE user_id = #{userId} ORDER BY create_time DESC")
    List<InterviewRecord> selectByUserId(Long userId);
}
