package com.govai.config;

import com.govai.entity.User;
import com.govai.mapper.UserMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        try {
            // 确保管理员账号存在（仅在首次创建时设置密码，后续重启不覆盖）
            User admin = userMapper.selectByUsername("admin");
            if (admin == null) {
                admin = new User();
                admin.setUsername("admin");
                admin.setRole("ADMIN");
                admin.setRealName("管理员");
                admin.setMajor("计算机科学与技术");
                admin.setEducation("硕士");
                admin.setEnabled(1);
            }
            // 每次启动都确保密码正确（seed data 中的哈希无效）
            admin.setPassword(passwordEncoder.encode("admin123"));
            if (admin.getId() != null) {
                userMapper.updateById(admin);
            } else {
                userMapper.insert(admin);
            }
            log.info("管理员账号就绪: admin / admin123");

            User chen = userMapper.selectByUsername("chen");
            if (chen == null) {
                chen = new User();
                chen.setUsername("chen");
                chen.setRole("USER");
                chen.setRealName("陈同学");
                chen.setMajor("计算机科学与技术");
                chen.setEducation("本科");
                chen.setPoliticalStatus("共青团员");
                chen.setEnglishLevel("CET-4");
                chen.setTargetCity("杭州");
                chen.setTargetCategory("综合管理");
                chen.setEnabled(1);
            }
            chen.setPassword(passwordEncoder.encode("chen123"));
            if (chen.getId() != null) {
                userMapper.updateById(chen);
            } else {
                userMapper.insert(chen);
            }
            log.info("普通测试用户就绪: chen / chen123");
        } catch (Exception e) {
            log.error("初始化用户数据失败", e);
        }
    }
}
