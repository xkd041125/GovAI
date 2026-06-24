package com.govai.service;

import com.govai.dto.response.AdminSummaryDTO;

public interface AdminService {

    /**
     * 获取管理后台概览数据
     *
     * @return 概览数据
     */
    AdminSummaryDTO getSummary();
}
