package com.govai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.govai.entity.PolicyDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface PolicyDocumentMapper extends BaseMapper<PolicyDocument> {

    @Select("SELECT * FROM policy_document WHERE vector_status = #{status}")
    List<PolicyDocument> selectByVectorStatus(@Param("status") String status);

    /** 获取所有政策文档（供Agent服务同步用） */
    @Select("SELECT id, title, content, source, publish_time, category FROM policy_document ORDER BY publish_time DESC")
    List<PolicyDocument> selectAllForSync();
}
