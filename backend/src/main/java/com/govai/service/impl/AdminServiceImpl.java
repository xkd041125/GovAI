package com.govai.service.impl;

import com.govai.dto.response.AdminSummaryDTO;
import com.govai.mapper.InterviewRecordMapper;
import com.govai.mapper.PolicyDocumentMapper;
import com.govai.mapper.PositionMapper;
import com.govai.mapper.QuestionMapper;
import com.govai.mapper.UserMapper;
import com.govai.service.AdminService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AdminServiceImpl implements AdminService {

    @Autowired
    private PositionMapper positionMapper;

    @Autowired
    private PolicyDocumentMapper policyDocumentMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private UserMapper userMapper;

    @Override
    public AdminSummaryDTO getSummary() {
        log.info("获取管理后台概览数据");

        // 统计各表数量
        long positionCount = positionMapper.selectCount(null);
        long policyCount = policyDocumentMapper.selectCount(null);
        long questionCount = questionMapper.selectCount(null);
        long userCount = userMapper.selectCount(null);

        // 统计已向量化文档数量
        long vectorizedCount = policyDocumentMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<
                        com.govai.entity.PolicyDocument>()
                        .eq(com.govai.entity.PolicyDocument::getVectorStatus, "PROCESSED")
        );

        // 最后导入时间（从系统属性获取，如果没有则默认显示）
        String lastImportTime = System.getProperty("admin.lastImportTime");
        if (lastImportTime == null) {
            lastImportTime = "2025-12-01 00:00:00";
        }

        return AdminSummaryDTO.builder()
                .positionCount(positionCount)
                .policyCount(policyCount)
                .questionCount(questionCount)
                .userCount(userCount)
                .vectorizedCount(vectorizedCount)
                .lastImportTime(lastImportTime)
                .build();
    }
}
