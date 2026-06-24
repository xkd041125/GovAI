package com.govai.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.govai.dto.request.RecommendRequest;
import com.govai.dto.response.PositionScoreDTO;
import com.govai.dto.response.RecommendResultDTO;
import com.govai.dto.response.UserProfileDTO;
import com.govai.entity.Position;
import com.govai.entity.PositionHistory;
import com.govai.entity.User;
import com.govai.enums.EducationEnum;
import com.govai.mapper.PositionHistoryMapper;
import com.govai.mapper.PositionMapper;
import com.govai.mapper.UserMapper;
import com.govai.service.RecommendationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class RecommendationServiceImpl implements RecommendationService {

    @Autowired
    private PositionMapper positionMapper;

    @Autowired
    private PositionHistoryMapper positionHistoryMapper;

    @Autowired
    private UserMapper userMapper;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 计算机大类相关关键词 */
    private static final Set<String> COMPUTER_CATEGORY_MAJORS = Set.of(
            "计算机", "软件", "网络", "数据", "信息", "人工智能", "电子", "通信", "自动化", "智能", "数字"
    );

    @Override
    public RecommendResultDTO recommend(RecommendRequest req, Long userId) {
        // 1. 从请求或用户画像中获取用户信息
        String major = req.getMajor();
        String education = req.getEducation();
        String politicalStatus = req.getPoliticalStatus();
        String englishLevel = req.getEnglishLevel();
        String targetCity = req.getTargetCity();
        String targetCategory = req.getTargetCategory();

        // 如果用户已登录且某些字段未提供，从数据库补齐
        if (userId != null) {
            User user = userMapper.selectById(userId);
            if (user != null) {
                if (major == null) major = user.getMajor();
                if (education == null) education = user.getEducation();
                if (politicalStatus == null) politicalStatus = user.getPoliticalStatus();
                if (englishLevel == null) englishLevel = user.getEnglishLevel();
                if (targetCity == null) targetCity = user.getTargetCity();
                if (targetCategory == null) targetCategory = user.getTargetCategory();
            }
        }

        log.info("开始推荐: major={}, education={}, politicalStatus={}, englishLevel={}, targetCity={}, targetCategory={}",
                major, education, politicalStatus, englishLevel, targetCity, targetCategory);

        // 2. 获取所有活跃岗位
        List<Position> allPositions = positionMapper.selectActivePositions();
        if (allPositions == null || allPositions.isEmpty()) {
            log.warn("无活跃岗位数据");
            return RecommendResultDTO.builder()
                    .profile(buildProfile(major, education, politicalStatus, englishLevel, targetCity, targetCategory))
                    .eligible(Collections.emptyList())
                    .ineligible(Collections.emptyList())
                    .build();
        }

        // 3. 批量获取岗位历史数据（最近年份的ratio）
        Map<Long, Double> latestRatioMap = getLatestRatioMap();

        // 4. 两阶段推荐
        List<PositionScoreDTO> scoredList = new ArrayList<>();

        for (Position position : allPositions) {
            // 解析专业要求
            String[] majorRequirements = parseMajorRequirements(position.getMajorRequirement());

            // ---- 阶段一：硬性过滤 ----
            int majorScore = matchMajor(major, majorRequirements);
            int eduScore = matchEducation(education, position.getEducationRequirement());
            int politicalScore = matchPolitical(politicalStatus, position.getPoliticalRequirement());
            int englishScore = matchEnglish(englishLevel, position.getEnglishRequirement());

            List<String> reasons = new ArrayList<>();
            boolean eligible = true;

            if (majorScore == 0) {
                eligible = false;
                reasons.add("专业不符合要求");
            }
            if (eduScore == 0) {
                eligible = false;
                reasons.add("学历不符合要求");
            }
            if (politicalScore == 0) {
                eligible = false;
                reasons.add("政治面貌不符合要求");
            }
            if (englishScore == 0) {
                eligible = false;
                reasons.add("英语等级不符合要求");
            }

            // ---- 阶段二：加权评分 ----
            double regionScore = calcRegionScore(targetCity, position.getCity());
            double recruitScore = calcRecruitScore(position.getRecruitNum());
            Double ratio = latestRatioMap.getOrDefault(position.getId(), 100.0);
            double hotScore = calcHotScore(ratio);

            int totalScore = (int) Math.round(
                    majorScore * 0.35
                            + eduScore * 0.20
                            + politicalScore * 0.10
                            + regionScore * 0.15
                            + recruitScore * 0.10
                            + hotScore * 0.10
            );

            // 不可报考岗位得分上限49
            if (!eligible) {
                totalScore = Math.min(totalScore, 49);
            }

            // 确定风险等级
            String risk = determineRisk(totalScore, eligible);

            // 构建DTO
            PositionScoreDTO dto = buildPositionScoreDTO(position, ratio, totalScore, eligible, risk, reasons);
            scoredList.add(dto);
        }

        // 5. 排序：eligible降序、score降序
        scoredList.sort((a, b) -> {
            int cmp = Boolean.compare(b.getEligible(), a.getEligible());
            if (cmp == 0) {
                cmp = Integer.compare(b.getScore(), a.getScore());
            }
            return cmp;
        });

        // 6. 分割eligible和ineligible
        List<PositionScoreDTO> eligibleList = scoredList.stream()
                .filter(PositionScoreDTO::getEligible)
                .collect(Collectors.toList());
        List<PositionScoreDTO> ineligibleList = scoredList.stream()
                .filter(s -> !s.getEligible())
                .collect(Collectors.toList());

        // 7. 如果用户已登录，更新其画像
        if (userId != null) {
            updateUserProfile(userId, req, major, education, politicalStatus, englishLevel, targetCity, targetCategory);
        }

        log.info("推荐完成: eligibleCount={}, ineligibleCount={}", eligibleList.size(), ineligibleList.size());

        return RecommendResultDTO.builder()
                .profile(buildProfile(major, education, politicalStatus, englishLevel, targetCity, targetCategory))
                .eligible(eligibleList)
                .ineligible(ineligibleList)
                .build();
    }

    // ==================== 阶段一：硬性过滤 ====================

    /**
     * 学历匹配
     */
    private int matchEducation(String userEdu, String requirement) {
        if (requirement == null || requirement.isBlank()) return 100;
        if ("不限".equals(requirement.trim())) return 100;
        if (userEdu == null || userEdu.isBlank()) return 0;

        int userLevel = getEducationLevel(userEdu);
        if (userLevel == 0) return 0;

        String req = requirement.trim();
        if (req.contains("博士") && userLevel >= 4) return 100;
        if (req.contains("硕士") && userLevel >= 3) return 100;
        if (req.contains("本科") && userLevel >= 2) return 100;

        // 精确匹配
        if (req.contains(userEdu)) return 100;

        return 0;
    }

    /**
     * 专业匹配
     */
    private int matchMajor(String userMajor, String[] requirements) {
        if (userMajor == null || userMajor.isBlank()) return 0;
        if (requirements == null || requirements.length == 0) return 75; // 无要求视为不限

        for (String req : requirements) {
            String trimmed = req.trim();
            if (trimmed.isEmpty()) continue;
            if ("不限".equals(trimmed)) return 75;
            if (trimmed.equals(userMajor)) return 100;
            // 专业包含关系匹配
            if (trimmed.contains(userMajor) || userMajor.contains(trimmed)) return 100;
            // 计算机大类匹配
            if (isComputerCategoryMatch(userMajor, trimmed)) return 82;
        }
        return 0;
    }

    /**
     * 政治面貌匹配
     */
    private int matchPolitical(String userStatus, String requirement) {
        if (requirement == null || requirement.isBlank() || "不限".equals(requirement.trim())) return 100;
        if (userStatus == null || userStatus.isBlank()) return 0;

        String req = requirement.trim();
        // 党员匹配（中共党员或中共预备党员均可）
        if (req.contains("党员") && userStatus.contains("党员")) return 100;
        // 精确匹配
        if (userStatus.equals(req)) return 100;
        return 0;
    }

    /**
     * 英语等级匹配
     */
    private int matchEnglish(String userLevel, String requirement) {
        if (requirement == null || requirement.isBlank() || "不限".equals(requirement.trim())) return 100;
        if (userLevel == null || userLevel.isBlank()) return 0;
        if (userLevel.equals(requirement.trim())) return 100;
        return 0;
    }

    // ==================== 阶段二：加权评分 ====================

    /**
     * 地区得分：目标城市与岗位所在城市匹配度
     */
    private double calcRegionScore(String targetCity, String positionCity) {
        if (targetCity == null || targetCity.isBlank()) return 65;
        if (positionCity == null) return 65;
        if (targetCity.equals(positionCity)) return 100;
        return 65;
    }

    /**
     * 招录人数得分
     */
    private double calcRecruitScore(Integer recruitNum) {
        if (recruitNum == null || recruitNum <= 0) return 55;
        return Math.min(100, 55 + recruitNum * 8);
    }

    /**
     * 竞争热度得分
     */
    private double calcHotScore(double ratio) {
        if (ratio <= 50) return 95;
        if (ratio <= 80) return 82;
        if (ratio <= 120) return 68;
        return 52;
    }

    // ==================== 辅助方法 ====================

    /**
     * 获取学历等级
     */
    private int getEducationLevel(String education) {
        try {
            return EducationEnum.fromLabel(education).getLevel();
        } catch (Exception e) {
            // 尝试模糊匹配
            if (education.contains("博士")) return 4;
            if (education.contains("硕士") || education.contains("研究生")) return 3;
            if (education.contains("本科")) return 2;
            if (education.contains("专科") || education.contains("大专")) return 1;
            return 0;
        }
    }

    /**
     * 判断是否属于计算机大类匹配
     */
    private boolean isComputerCategoryMatch(String userMajor, String requirement) {
        boolean userInCategory = COMPUTER_CATEGORY_MAJORS.stream()
                .anyMatch(keyword -> userMajor.contains(keyword) || keyword.contains(userMajor));
        boolean reqInCategory = COMPUTER_CATEGORY_MAJORS.stream()
                .anyMatch(keyword -> requirement.contains(keyword) || keyword.contains(requirement));
        return userInCategory && reqInCategory;
    }

    /**
     * 解析专业要求字段（支持JSON数组和逗号分隔两种格式）
     */
    private String[] parseMajorRequirements(String majorRequirement) {
        if (majorRequirement == null || majorRequirement.isBlank()) {
            return new String[0];
        }
        // 尝试JSON数组解析
        String trimmed = majorRequirement.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            try {
                return objectMapper.readValue(trimmed, String[].class);
            } catch (JsonProcessingException e) {
                log.warn("JSON解析专业要求失败，尝试逗号分隔解析: {}", majorRequirement);
            }
        }
        // 按分隔符拆分
        return trimmed.split("[,，、;；/\\s]+");
    }

    /**
     * 获取每个岗位最新年份的竞争比
     */
    private Map<Long, Double> getLatestRatioMap() {
        List<PositionHistory> allHistories = positionHistoryMapper.selectList(
                new LambdaQueryWrapper<PositionHistory>()
                        .orderByDesc(PositionHistory::getYear)
        );

        if (allHistories == null || allHistories.isEmpty()) {
            return Collections.emptyMap();
        }

        // 按positionId分组，取最新的一条
        return allHistories.stream()
                .collect(Collectors.groupingBy(
                        PositionHistory::getPositionId,
                        Collectors.collectingAndThen(
                                Collectors.maxBy(Comparator.comparing(PositionHistory::getYear)),
                                opt -> opt.map(ph -> ph.getRatio() != null
                                                ? ph.getRatio().doubleValue()
                                                : 100.0)
                                        .orElse(100.0)
                        )
                ));
    }

    /**
     * 确定风险等级
     */
    private String determineRisk(int score, boolean eligible) {
        if (!eligible) return "不符合条件";
        if (score >= 85) return "低风险";
        if (score >= 70) return "中等风险";
        if (score >= 50) return "较高风险";
        return "高风险";
    }

    /**
     * 构建PositionScoreDTO
     */
    private PositionScoreDTO buildPositionScoreDTO(Position position, Double ratio,
                                                   Integer score, Boolean eligible,
                                                   String risk, List<String> reasons) {
        PositionScoreDTO dto = PositionScoreDTO.builder()
                .id(position.getId())
                .year(position.getYear())
                .positionName(position.getPositionName())
                .department(position.getDepartment())
                .city(position.getCity())
                .category(position.getCategory())
                .majorRequirement(position.getMajorRequirement())
                .educationRequirement(position.getEducationRequirement())
                .politicalRequirement(position.getPoliticalRequirement())
                .englishRequirement(position.getEnglishRequirement())
                .grassrootsRequired(position.getGrassrootsRequired())
                .recruitNum(position.getRecruitNum())
                .description(position.getDescription())
                .remark(position.getRemark())
                .isActive(position.getIsActive())
                .createTime(position.getCreateTime())
                .updateTime(position.getUpdateTime())
                .ratio(ratio)
                .score(score)
                .eligible(eligible)
                .risk(risk)
                .reasons(reasons)
                .build();
        return dto;
    }

    /**
     * 构建用户画像DTO
     */
    private UserProfileDTO buildProfile(String major, String education, String politicalStatus,
                                        String englishLevel, String targetCity, String targetCategory) {
        return UserProfileDTO.builder()
                .major(major)
                .education(education)
                .politicalStatus(politicalStatus)
                .englishLevel(englishLevel)
                .targetCity(targetCity)
                .targetCategory(targetCategory)
                .build();
    }

    /**
     * 更新用户画像
     */
    private void updateUserProfile(Long userId, RecommendRequest req, String major, String education,
                                   String politicalStatus, String englishLevel,
                                   String targetCity, String targetCategory) {
        try {
            User user = userMapper.selectById(userId);
            if (user == null) return;

            boolean updated = false;

            // 只在请求提供了对应字段时才更新
            if (req.getMajor() != null && !req.getMajor().equals(user.getMajor())) {
                user.setMajor(req.getMajor());
                updated = true;
            }
            if (req.getEducation() != null && !req.getEducation().equals(user.getEducation())) {
                user.setEducation(req.getEducation());
                updated = true;
            }
            if (req.getPoliticalStatus() != null && !req.getPoliticalStatus().equals(user.getPoliticalStatus())) {
                user.setPoliticalStatus(req.getPoliticalStatus());
                updated = true;
            }
            if (req.getEnglishLevel() != null && !req.getEnglishLevel().equals(user.getEnglishLevel())) {
                user.setEnglishLevel(req.getEnglishLevel());
                updated = true;
            }
            if (req.getTargetCity() != null && !req.getTargetCity().equals(user.getTargetCity())) {
                user.setTargetCity(req.getTargetCity());
                updated = true;
            }
            if (req.getTargetCategory() != null && !req.getTargetCategory().equals(user.getTargetCategory())) {
                user.setTargetCategory(req.getTargetCategory());
                updated = true;
            }

            if (updated) {
                user.setUpdateTime(LocalDateTime.now());
                userMapper.updateById(user);
                log.info("用户画像已更新: userId={}", userId);
            }
        } catch (Exception e) {
            log.warn("更新用户画像失败: userId={}", userId, e);
        }
    }
}
