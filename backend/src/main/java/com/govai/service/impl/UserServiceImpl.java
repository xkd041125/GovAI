package com.govai.service.impl;

import com.govai.common.Constants;
import com.govai.common.ErrorCode;
import com.govai.dto.request.ChangePasswordRequest;
import com.govai.dto.request.LoginRequest;
import com.govai.dto.request.ProfileUpdateRequest;
import com.govai.dto.request.RegisterRequest;
import com.govai.dto.response.DashboardDTO;
import com.govai.dto.response.DashboardDTO.StatCard;
import com.govai.dto.response.DashboardDTO.TopPosition;
import com.govai.dto.response.LoginResponse;
import com.govai.dto.response.UserProfileDTO;
import com.govai.entity.Position;
import com.govai.entity.User;
import com.govai.exception.BusinessException;
import com.govai.mapper.PositionMapper;
import com.govai.mapper.UserMapper;
import com.govai.security.JwtTokenProvider;
import com.govai.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private PositionMapper positionMapper;

    @Autowired(required = false)
    private StringRedisTemplate stringRedisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LoginResponse register(RegisterRequest req) {
        // 检查用户名是否已存在
        User existing = userMapper.selectByUsername(req.getUsername());
        if (existing != null) {
            throw new BusinessException(ErrorCode.USERNAME_EXISTS);
        }

        // 创建新用户
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setPhone(req.getPhone());
        user.setRealName(req.getRealName());
        user.setRole(Constants.ROLE_USER);
        user.setEnabled(1);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        userMapper.insert(user);

        // 生成Token
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        // 缓存accessToken到Redis
        if (stringRedisTemplate != null) {
            stringRedisTemplate.opsForValue().set(
                    Constants.REDIS_TOKEN_PREFIX + user.getId(),
                    accessToken,
                    2, TimeUnit.HOURS
            );
        }

        log.info("用户注册成功: username={}, userId={}", user.getUsername(), user.getId());

        return LoginResponse.builder()
                .tokenType(Constants.TOKEN_PREFIX.trim())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(2 * 60 * 60 * 1000L) // 2小时
                .userId(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .realName(user.getRealName())
                .build();
    }

    @Override
    public LoginResponse login(LoginRequest req) {
        // 查询用户
        User user = userMapper.selectByUsername(req.getUsername());
        if (user == null) {
            throw new BusinessException(ErrorCode.WRONG_PASSWORD);
        }

        // 验证密码
        if (!passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.WRONG_PASSWORD);
        }

        // 检查用户是否被禁用
        if (user.getEnabled() == null || user.getEnabled() == 0) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "账户已被禁用");
        }

        // 生成双Token
        String accessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), user.getRole());
        String refreshToken = jwtTokenProvider.generateRefreshToken(user.getId());

        // 将accessToken缓存到Redis
        if (stringRedisTemplate != null) {
            stringRedisTemplate.opsForValue().set(
                    Constants.REDIS_TOKEN_PREFIX + user.getId(),
                    accessToken,
                    2, TimeUnit.HOURS
            );
        }

        log.info("用户登录成功: username={}, userId={}", user.getUsername(), user.getId());

        return LoginResponse.builder()
                .tokenType(Constants.TOKEN_PREFIX.trim())
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .expiresIn(2 * 60 * 60 * 1000L) // 2小时
                .userId(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .realName(user.getRealName())
                .build();
    }

    @Override
    public LoginResponse refreshToken(String refreshToken) {
        // 验证refreshToken
        if (refreshToken == null || !jwtTokenProvider.validateToken(refreshToken)) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID);
        }

        // 从refreshToken中提取userId
        Long userId = jwtTokenProvider.getUserIdFromToken(refreshToken);
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.TOKEN_INVALID, "用户不存在");
        }

        // 生成新的accessToken
        String newAccessToken = jwtTokenProvider.generateAccessToken(user.getId(), user.getUsername(), user.getRole());

        // 更新Redis缓存
        if (stringRedisTemplate != null) {
            stringRedisTemplate.opsForValue().set(
                    Constants.REDIS_TOKEN_PREFIX + user.getId(),
                    newAccessToken,
                    2, TimeUnit.HOURS
            );
        }

        log.info("Token刷新成功: userId={}", user.getId());

        return LoginResponse.builder()
                .tokenType(Constants.TOKEN_PREFIX.trim())
                .accessToken(newAccessToken)
                .refreshToken(refreshToken) // 复用原refreshToken
                .expiresIn(2 * 60 * 60 * 1000L)
                .userId(user.getId())
                .username(user.getUsername())
                .role(user.getRole())
                .realName(user.getRealName())
                .build();
    }

    @Override
    public UserProfileDTO getProfile(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }
        return convertToProfileDTO(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProfile(Long userId, ProfileUpdateRequest req) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }

        // 仅更新非空字段
        if (req.getMajor() != null) {
            user.setMajor(req.getMajor());
        }
        if (req.getEducation() != null) {
            user.setEducation(req.getEducation());
        }
        if (req.getPoliticalStatus() != null) {
            user.setPoliticalStatus(req.getPoliticalStatus());
        }
        if (req.getEnglishLevel() != null) {
            user.setEnglishLevel(req.getEnglishLevel());
        }
        if (req.getTargetCity() != null) {
            user.setTargetCity(req.getTargetCity());
        }
        if (req.getTargetCategory() != null) {
            user.setTargetCategory(req.getTargetCategory());
        }
        if (req.getPhone() != null) {
            user.setPhone(req.getPhone());
        }
        if (req.getRealName() != null) {
            user.setRealName(req.getRealName());
        }
        if (req.getAvatarUrl() != null) {
            user.setAvatarUrl(req.getAvatarUrl());
        }

        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        log.info("用户画像更新成功: userId={}", userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changePassword(Long userId, ChangePasswordRequest req) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }

        // 验证旧密码
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ErrorCode.WRONG_PASSWORD, "旧密码不正确");
        }

        // 加密新密码并更新
        user.setPassword(passwordEncoder.encode(req.getNewPassword()));
        user.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(user);

        // 清除Redis中的token缓存，强制重新登录
        if (stringRedisTemplate != null) {
            stringRedisTemplate.delete(Constants.REDIS_TOKEN_PREFIX + userId);
        }

        log.info("密码修改成功: userId={}", userId);
    }

    @Override
    public DashboardDTO getDashboard(Long userId) {
        // 获取用户画像
        UserProfileDTO profile = getProfile(userId);

        // 构造统计数据
        List<StatCard> stats = buildStats();

        // 生成今日任务列表
        List<String> tasks = buildDailyTasks();

        // 获取排名前3岗位
        List<TopPosition> topPositions = buildTopPositions();

        return DashboardDTO.builder()
                .profile(profile)
                .stats(stats)
                .tasks(tasks)
                .topPositions(topPositions)
                .build();
    }

    /**
     * 构建统计数据
     */
    private List<StatCard> buildStats() {
        List<StatCard> stats = new ArrayList<>();

        // 可推荐岗位数
        List<Position> activePositions = positionMapper.selectActivePositions();
        int positionCount = activePositions != null ? activePositions.size() : 0;
        stats.add(StatCard.builder()
                .label("可推荐岗位")
                .value(String.valueOf(positionCount))
                .unit("个")
                .build());

        // 今日学习任务
        stats.add(StatCard.builder()
                .label("今日任务")
                .value("4")
                .unit("项")
                .build());

        // 备考天数（预留，后续可改为从用户注册时间计算）
        stats.add(StatCard.builder()
                .label("备考天数")
                .value("--")
                .unit("天")
                .build());

        return stats;
    }

    /**
     * 构建今日任务列表
     */
    private List<String> buildDailyTasks() {
        List<String> tasks = new ArrayList<>();
        tasks.add("查看今日推荐岗位");
        tasks.add("完成一套行测模拟题");
        tasks.add("学习时政热点政策");
        tasks.add("查看岗位竞争分析");
        return tasks;
    }

    /**
     * 构建排名前3的推荐岗位（当前取前3个活跃岗位作为占位，
     * 后续可接入匹配算法按 score 排序）
     */
    private List<TopPosition> buildTopPositions() {
        List<Position> activePositions = positionMapper.selectActivePositions();
        if (activePositions == null || activePositions.isEmpty()) {
            return new ArrayList<>();
        }

        return activePositions.stream()
                .limit(3)
                .map(p -> TopPosition.builder()
                        .id(p.getId())
                        .name(p.getPositionName())
                        .department(p.getDepartment())
                        .city(p.getCity())
                        .score(90) // 占位分数，后续由匹配算法计算
                        .build())
                .collect(Collectors.toList());
    }

    /**
     * 将 User 实体转换为 UserProfileDTO
     */
    private UserProfileDTO convertToProfileDTO(User user) {
        UserProfileDTO dto = new UserProfileDTO();
        BeanUtils.copyProperties(user, dto);
        return dto;
    }
}
