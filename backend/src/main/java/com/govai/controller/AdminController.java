package com.govai.controller;

import com.govai.common.ErrorCode;
import com.govai.common.PageResult;
import com.govai.common.Result;
import com.govai.dto.response.AdminSummaryDTO;
import com.govai.entity.PolicyDocument;
import com.govai.entity.Position;
import com.govai.entity.Question;
import com.govai.entity.User;
import com.govai.exception.BusinessException;
import com.govai.mapper.PolicyDocumentMapper;
import com.govai.mapper.PositionMapper;
import com.govai.mapper.QuestionMapper;
import com.govai.mapper.UserMapper;
import com.govai.service.AdminService;
import com.govai.service.RagService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/admin")
@Tag(name = "管理后台", description = "管理后台接口，需ADMIN角色访问")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @Autowired
    private RagService ragService;

    @Autowired
    private PolicyDocumentMapper policyDocumentMapper;

    @Autowired
    private PositionMapper positionMapper;

    @Autowired
    private QuestionMapper questionMapper;

    @Autowired
    private UserMapper userMapper;

    // ==================== 概览 ====================

    @GetMapping("/summary")
    @Operation(summary = "获取概览数据", description = "返回管理后台各模块的统计数据")
    public Result<AdminSummaryDTO> getSummary() {
        log.info("获取管理后台概览");
        return Result.success(adminService.getSummary());
    }

    // ==================== 政策文档管理 ====================

    @PostMapping("/policies")
    @Operation(summary = "新增政策文档", description = "添加新的政策文档到知识库")
    public Result<Void> addPolicy(@Valid @RequestBody PolicyDocument doc) {
        log.info("新增政策文档: title={}", doc.getTitle());
        doc.setVectorStatus("PENDING");
        doc.setCreateTime(LocalDateTime.now());
        doc.setUpdateTime(LocalDateTime.now());
        policyDocumentMapper.insert(doc);
        return Result.success();
    }

    @PutMapping("/policies/{id}")
    @Operation(summary = "修改政策文档", description = "更新指定政策文档的内容")
    public Result<Void> updatePolicy(@PathVariable Long id, @RequestBody PolicyDocument doc) {
        log.info("修改政策文档: id={}", id);
        PolicyDocument existing = policyDocumentMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "政策文档不存在");
        }

        doc.setId(id);
        doc.setUpdateTime(LocalDateTime.now());
        // 保留原有向量状态
        if (doc.getVectorStatus() == null) {
            doc.setVectorStatus(existing.getVectorStatus());
        }
        policyDocumentMapper.updateById(doc);
        return Result.success();
    }

    @DeleteMapping("/policies/{id}")
    @Operation(summary = "删除政策文档", description = "从知识库中删除指定政策文档")
    public Result<Void> deletePolicy(@PathVariable Long id) {
        log.info("删除政策文档: id={}", id);
        PolicyDocument existing = policyDocumentMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "政策文档不存在");
        }
        policyDocumentMapper.deleteById(id);
        return Result.success();
    }

    @PostMapping("/policies/{id}/vectorize")
    @Operation(summary = "向量化文档", description = "对指定政策文档进行向量化处理，写入RAG索引")
    public Result<Void> vectorizePolicy(@PathVariable Long id) {
        log.info("向量化文档: id={}", id);
        ragService.vectorizeDocument(id);
        return Result.success();
    }

    @PostMapping("/policies/vectorize-all")
    @Operation(summary = "批量向量化", description = "对所有待处理的政策文档进行向量化")
    public Result<Void> vectorizeAllPolicies() {
        log.info("批量向量化所有待处理文档");
        ragService.vectorizeAllPending();
        return Result.success();
    }

    @GetMapping("/policies")
    @Operation(summary = "政策文档列表", description = "分页查询政策文档列表")
    public Result<PageResult<PolicyDocument>> listPolicies(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        log.info("查询政策文档列表: page={}, size={}, keyword={}", page, size, keyword);

        Page<PolicyDocument> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<PolicyDocument> wrapper = new LambdaQueryWrapper<PolicyDocument>()
                .orderByDesc(PolicyDocument::getCreateTime);

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(PolicyDocument::getTitle, keyword)
                    .or()
                    .like(PolicyDocument::getContent, keyword);
        }

        Page<PolicyDocument> result = policyDocumentMapper.selectPage(pageParam, wrapper);
        return Result.success(PageResult.of(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize()));
    }

    // ==================== 岗位管理 ====================

    @GetMapping("/positions")
    @Operation(summary = "岗位列表", description = "分页查询所有岗位")
    public Result<PageResult<Position>> listPositions(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        Page<Position> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Position> wrapper = new LambdaQueryWrapper<Position>()
                .orderByDesc(Position::getCreateTime);
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(Position::getPositionName, keyword)
                   .or().like(Position::getDepartment, keyword);
        }
        Page<Position> result = positionMapper.selectPage(pageParam, wrapper);
        return Result.success(PageResult.of(result.getRecords(), result.getTotal(), page, size));
    }

    @GetMapping("/questions")
    @Operation(summary = "题目列表", description = "分页查询所有题目")
    public Result<PageResult<Question>> listQuestions(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String type) {
        Page<Question> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<Question> wrapper = new LambdaQueryWrapper<Question>()
                .orderByDesc(Question::getCreateTime);
        if (type != null && !type.isEmpty()) {
            wrapper.eq(Question::getType, type);
        }
        Page<Question> result = questionMapper.selectPage(pageParam, wrapper);
        return Result.success(PageResult.of(result.getRecords(), result.getTotal(), page, size));
    }

    @PostMapping("/positions")
    @Operation(summary = "新增岗位", description = "添加新的公务员招录岗位")
    public Result<Void> addPosition(@Valid @RequestBody Position position) {
        log.info("新增岗位: name={}, department={}", position.getPositionName(), position.getDepartment());
        position.setIsActive(1);
        position.setCreateTime(LocalDateTime.now());
        position.setUpdateTime(LocalDateTime.now());
        positionMapper.insert(position);
        return Result.success();
    }

    @PostMapping("/positions/import")
    @Operation(summary = "批量导入岗位", description = "接收JSON数组批量导入岗位数据")
    public Result<Map<String, Integer>> importPositions(@RequestBody List<Position> positions) {
        log.info("批量导入岗位: 共{}条", positions.size());
        int success = 0, fail = 0;
        for (Position pos : positions) {
            try {
                pos.setIsActive(1);
                pos.setCreateTime(LocalDateTime.now());
                pos.setUpdateTime(LocalDateTime.now());
                positionMapper.insert(pos);
                success++;
            } catch (Exception e) {
                log.warn("导入岗位失败: name={}, error={}", pos.getPositionName(), e.getMessage());
                fail++;
            }
        }
        log.info("批量导入完成: 成功{}条, 失败{}条", success, fail);
        Map<String, Integer> result = new java.util.HashMap<>();
        result.put("success", success);
        result.put("fail", fail);
        result.put("total", positions.size());
        return Result.success(result);
    }

    @PutMapping("/positions/{id}")
    @Operation(summary = "修改岗位", description = "更新指定岗位信息")
    public Result<Void> updatePosition(@PathVariable Long id, @RequestBody Position position) {
        log.info("修改岗位: id={}", id);
        Position existing = positionMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        position.setId(id);
        position.setUpdateTime(LocalDateTime.now());
        positionMapper.updateById(position);
        return Result.success();
    }

    @DeleteMapping("/positions/{id}")
    @Operation(summary = "删除岗位", description = "删除指定招录岗位（软删除，标记is_active=0）")
    public Result<Void> deletePosition(@PathVariable Long id) {
        log.info("删除岗位: id={}", id);
        Position existing = positionMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "岗位不存在");
        }
        existing.setIsActive(0);
        existing.setUpdateTime(LocalDateTime.now());
        positionMapper.updateById(existing);
        return Result.success();
    }

    // ==================== 题目管理 ====================

    @PostMapping("/questions")
    @Operation(summary = "新增题目", description = "添加新的行测/申论题目")
    public Result<Void> addQuestion(@Valid @RequestBody Question question) {
        log.info("新增题目: title={}, type={}", question.getTitle(), question.getType());
        question.setIsActive(1);
        question.setCreateTime(LocalDateTime.now());
        question.setUpdateTime(LocalDateTime.now());
        questionMapper.insert(question);
        return Result.success();
    }

    @PostMapping("/questions/import")
    @Operation(summary = "批量导入题目", description = "接收JSON数组批量导入题库")
    public Result<Map<String, Integer>> importQuestions(@RequestBody List<Question> questions) {
        log.info("批量导入题目: 共{}条", questions.size());
        int success = 0, fail = 0;
        for (Question q : questions) {
            try {
                q.setIsActive(1);
                q.setCreateTime(LocalDateTime.now());
                q.setUpdateTime(LocalDateTime.now());
                questionMapper.insert(q);
                success++;
            } catch (Exception e) {
                log.warn("导入题目失败: title={}, error={}", q.getTitle(), e.getMessage());
                fail++;
            }
        }
        log.info("批量导入题目完成: 成功{}条, 失败{}条", success, fail);
        Map<String, Integer> result = new java.util.HashMap<>();
        result.put("success", success);
        result.put("fail", fail);
        result.put("total", questions.size());
        return Result.success(result);
    }

    @PutMapping("/questions/{id}")
    @Operation(summary = "修改题目", description = "更新指定题目的内容")
    public Result<Void> updateQuestion(@PathVariable Long id, @RequestBody Question question) {
        log.info("修改题目: id={}", id);
        Question existing = questionMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在");
        }
        question.setId(id);
        question.setUpdateTime(LocalDateTime.now());
        questionMapper.updateById(question);
        return Result.success();
    }

    @DeleteMapping("/questions/{id}")
    @Operation(summary = "删除题目", description = "删除指定题目（软删除）")
    public Result<Void> deleteQuestion(@PathVariable Long id) {
        log.info("删除题目: id={}", id);
        Question existing = questionMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "题目不存在");
        }
        existing.setIsActive(0);
        existing.setUpdateTime(LocalDateTime.now());
        questionMapper.updateById(existing);
        return Result.success();
    }

    // ==================== 用户管理 ====================

    @GetMapping("/users")
    @Operation(summary = "用户列表", description = "分页查询所有注册用户")
    public Result<PageResult<User>> listUsers(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long size,
            @RequestParam(required = false) String keyword) {
        log.info("查询用户列表: page={}, size={}, keyword={}", page, size, keyword);

        Page<User> pageParam = new Page<>(page, size);
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<User>()
                .orderByDesc(User::getCreateTime);

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like(User::getUsername, keyword)
                    .or()
                    .like(User::getRealName, keyword)
                    .or()
                    .like(User::getPhone, keyword);
        }

        Page<User> result = userMapper.selectPage(pageParam, wrapper);
        return Result.success(PageResult.of(result.getRecords(), result.getTotal(),
                result.getCurrent(), result.getSize()));
    }

    @PutMapping("/users/{id}/role")
    @Operation(summary = "修改用户角色", description = "修改指定用户的角色（USER/ADMIN）")
    public Result<Void> updateUserRole(@PathVariable Long id, @RequestBody String role) {
        log.info("修改用户角色: id={}, role={}", id, role);
        User existing = userMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "用户不存在");
        }

        // 校验角色值
        if (!"USER".equals(role) && !"ADMIN".equals(role)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "无效的角色值，仅支持 USER 或 ADMIN");
        }

        existing.setRole(role);
        existing.setUpdateTime(LocalDateTime.now());
        userMapper.updateById(existing);
        return Result.success();
    }
}
