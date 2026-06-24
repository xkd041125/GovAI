package com.govai.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.govai.dto.request.InterviewEvaluateRequest;
import com.govai.dto.request.InterviewFollowupRequest;
import com.govai.dto.response.FollowUpDTO;
import com.govai.dto.response.InterviewQuestionDTO;
import com.govai.dto.response.InterviewResultDTO;
import com.govai.entity.InterviewRecord;
import com.govai.exception.AiServiceException;
import com.govai.mapper.InterviewRecordMapper;
import com.govai.security.SecurityUtils;
import com.govai.service.AgentClientService;
import com.govai.service.DeepSeekService;
import com.govai.service.InterviewService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Slf4j
@Service
public class InterviewServiceImpl implements InterviewService {

    @Autowired
    private DeepSeekService deepSeekService;

    @Autowired
    private AgentClientService agentClientService;

    @Autowired
    private InterviewRecordMapper interviewRecordMapper;

    @Autowired
    private ObjectMapper objectMapper;

    // 预设题库
    private static final Map<String, List<PresetQuestion>> PRESET_QUESTIONS = new LinkedHashMap<>();

    static {
        // 综合管理类
        PRESET_QUESTIONS.put("综合管理", Arrays.asList(
                new PresetQuestion("某地推行「最多跑一次」改革过程中，部分窗口部门反映业务量激增导致服务质量下降。对此你怎么看？",
                        Arrays.asList("从改革初衷与执行落差的矛盾切入", "分析原因：业务流程、人员配置、技术支撑", "提出优化建议：流程再造、数字赋能、人员培训")),
                new PresetQuestion("你所在单位要组织一次关于优化营商环境的专题调研，领导让你负责，你将如何开展？",
                        Arrays.asList("明确调研目的和对象（企业、部门、专家）", "采用问卷+座谈+实地走访相结合的方式", "形成问题清单和建议报告，推动成果转化")),
                new PresetQuestion("单位里两位同事因工作分工产生矛盾，影响了团队协作。作为部门负责人，你会如何处理？",
                        Arrays.asList("分别沟通了解双方诉求和矛盾焦点", "从工作需要出发重新梳理分工", "建立定期沟通机制预防再次发生"))
        ));
        // 行政执法类
        PRESET_QUESTIONS.put("行政执法", Arrays.asList(
                new PresetQuestion("在开展市容环境整治过程中，遇到流动摊贩拒不配合甚至情绪激动的情况，作为一名执法队员，你会如何处理？",
                        Arrays.asList("保持冷静、表明身份、安抚情绪", "宣讲法律法规，说明执法依据", "坚持柔性执法与依法处置相结合")),
                new PresetQuestion("你所在的执法部门准备推行「非现场执法」模式，领导让你先进行可行性调研，你会重点考虑哪些方面？",
                        Arrays.asList("技术可行性：监控覆盖、数据采集、AI识别", "法律依据：执法程序合规性、证据效力", "群众接受度：宣传引导、申诉渠道"))
        ));
        // 公安技术类
        PRESET_QUESTIONS.put("公安技术", Arrays.asList(
                new PresetQuestion("在推进「智慧警务」建设过程中，你认为应如何平衡技术应用与公民隐私保护之间的关系？",
                        Arrays.asList("明确数据采集和使用的法律边界", "建立数据安全分级分类管理制度", "完善内部监督和群众监督机制")),
                new PresetQuestion("某辖区近期电信网络诈骗案件高发，领导安排你负责制定一套精准宣传防范方案，你会如何设计？",
                        Arrays.asList("数据分析：梳理高发类型、受害群体特征", "分类施策：针对不同群体采用差异化宣传方式", "技术反制：推广应用反诈APP，建立预警机制"))
        ));
        // 财经管理类
        PRESET_QUESTIONS.put("财经管理", Arrays.asList(
                new PresetQuestion("某地政府部门预算执行率偏低，你认为可能的原因有哪些？如何改进？",
                        Arrays.asList("原因分析：预算编制不科学、项目推进滞后、审批流程复杂", "改进建议：强化预算绩效管理、简化审批流程、加强督导")),
                new PresetQuestion("你所在的单位计划推行财务共享服务中心模式，领导让你评估可行性，你会从哪些维度进行分析？",
                        Arrays.asList("成本效益分析：建设投入vs长期节约", "业务流程再造：标准化、自动化程度", "风险控制：资金安全、内部控制"))
        ));
        // 默认（通用）
        PRESET_QUESTIONS.put("default", Arrays.asList(
                new PresetQuestion("请结合报考岗位，谈谈你对「全心全意为人民服务」这一宗旨的理解，以及你将如何在工作中践行？",
                        Arrays.asList("从宗旨的内涵和时代要求谈起", "结合报考岗位的具体职责来阐述", "提出具体的践行措施和工作目标")),
                new PresetQuestion("单位要开展一次「数字化改革」主题的培训活动，领导交给你组织，请谈谈你的工作思路。",
                        Arrays.asList("前期调研：了解同事的数字化技能短板", "内容设计：理论+实操+案例分析", "效果评估：培训后测试+跟踪反馈"))
        ));
    }

    @Override
    public InterviewQuestionDTO generateQuestion(String positionCategory) {
        log.info("生成面试题: positionCategory={}", positionCategory);

        // 1. 优先使用 LangGraph Agent 微服务
        try {
            if (agentClientService.isAvailable()) {
                log.info("使用 Agent 微服务生成面试题");
                return agentClientService.generateInterviewQuestion(positionCategory);
            }
        } catch (Exception e) {
            log.warn("Agent 微服务不可用，回退到 DeepSeek 直调: {}", e.getMessage());
        }

        // 2. 降级：用 DeepSeek 直接生成
        try {
            String prompt = buildGenerateQuestionPrompt(positionCategory);
            String response = deepSeekService.chatWithJsonMode(
                    "你是一名资深的浙江省公务员面试考官，请严格按照JSON格式输出。",
                    prompt
            );
            return parseGeneratedQuestion(response, positionCategory);
        } catch (AiServiceException e) {
            log.warn("DeepSeek不可用，使用预设题库: {}", e.getMessage());
            return fallbackQuestion(positionCategory);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public InterviewResultDTO evaluate(InterviewEvaluateRequest req) {
        log.info("面试评分: question={}, answerLength={}", req.getQuestion(),
                req.getAnswer() != null ? req.getAnswer().length() : 0);

        InterviewResultDTO result;

        // 1. 优先使用 LangGraph Agent 微服务
        try {
            if (agentClientService.isAvailable()) {
                log.info("使用 Agent 微服务进行面试评分");
                result = agentClientService.evaluateInterview(
                        req.getQuestion(), req.getAnswer(), req.getPositionCategory());
                saveInterviewRecord(req, result);
                return result;
            }
        } catch (Exception e) {
            log.warn("Agent 微服务不可用，回退到 DeepSeek 直调: {}", e.getMessage());
        }

        // 2. 降级：DeepSeek 直接评分
        try {
            String prompt = buildEvaluatePrompt(req.getQuestion(), req.getAnswer(), req.getPositionCategory());
            String response = deepSeekService.chatWithJsonMode(
                    "你是一名资深的浙江省公务员面试考官，请严格按照JSON格式输出评分结果。",
                    prompt
            );
            result = parseEvaluateResult(response, req);
        } catch (AiServiceException e) {
            log.warn("DeepSeek不可用，使用降级规则评分: {}", e.getMessage());
            result = fallbackEvaluate(req);
        }

        // 保存面试记录到interview_record表
        saveInterviewRecord(req, result);

        return result;
    }

    @Override
    public FollowUpDTO generateFollowup(InterviewFollowupRequest req) {
        log.info("生成追问: question={}, previousScore={}", req.getQuestion(), req.getPreviousScore());

        // 1. 优先使用 Agent 微服务
        try {
            if (agentClientService.isAvailable()) {
                log.info("使用 Agent 微服务生成追问");
                return agentClientService.generateInterviewFollowup(
                        req.getQuestion(), req.getAnswer(),
                        req.getPreviousScore(), req.getPositionCategory());
            }
        } catch (Exception e) {
            log.warn("Agent 微服务不可用，回退: {}", e.getMessage());
        }

        // 2. 降级
        try {
            String prompt = "基于以下面试题和回答，生成一道有针对性的追问问题。" +
                    "要求追问应针对回答中较薄弱的方面，考察考生的深度思考和应变能力。" +
                    "原题目：" + req.getQuestion() + "\n" +
                    "考生回答：" + req.getAnswer() + "\n" +
                    "上一轮评分：" + req.getPreviousScore() + "\n" +
                    "请只输出追问问题本身，不要加其他内容。";

            String question = deepSeekService.chat("你是一名资深的浙江省公务员面试考官。", prompt);
            return FollowUpDTO.builder()
                    .followUp(question)
                    .build();
        } catch (AiServiceException e) {
            log.warn("DeepSeek不可用，使用默认追问: {}", e.getMessage());
            return FollowUpDTO.builder()
                    .followUp("如果群众对处理结果仍不满意，你会如何进一步沟通并形成闭环？")
                    .build();
        }
    }

    // ==================== 私有方法 ====================

    /**
     * 构建生成题目的prompt
     */
    private String buildGenerateQuestionPrompt(String positionCategory) {
        return "请为浙江省公务员面试生成一道" + positionCategory + "类别的结构化面试题。" +
                "题目应符合该类别岗位特点，侧重考察综合分析能力、组织协调能力或应急处突能力。" +
                "请以JSON格式返回，包含以下字段：\n" +
                "{\n" +
                "  \"question\": \"面试题目\",\n" +
                "  \"tips\": [\"提示1\", \"提示2\", \"提示3\"]\n" +
                "}\n" +
                "岗位类别：" + positionCategory;
    }

    /**
     * 解析DeepSeek生成的题目
     */
    private InterviewQuestionDTO parseGeneratedQuestion(String json, String positionCategory) {
        try {
            JsonNode root = objectMapper.readTree(json);
            String question = root.has("question") ? root.get("question").asText() : "";
            List<String> tips = new ArrayList<>();
            if (root.has("tips") && root.get("tips").isArray()) {
                for (JsonNode tip : root.get("tips")) {
                    tips.add(tip.asText());
                }
            }
            return InterviewQuestionDTO.builder()
                    .positionName(positionCategory)
                    .question(question)
                    .tips(tips)
                    .build();
        } catch (Exception e) {
            log.error("解析生成的题目失败: {}", e.getMessage());
            return fallbackQuestion(positionCategory);
        }
    }

    /**
     * 从预设题库获取题目
     */
    private InterviewQuestionDTO fallbackQuestion(String positionCategory) {
        List<PresetQuestion> questions = PRESET_QUESTIONS.get(positionCategory);
        if (questions == null || questions.isEmpty()) {
            questions = PRESET_QUESTIONS.get("default");
        }

        PresetQuestion selected = questions.get(new Random().nextInt(questions.size()));
        return InterviewQuestionDTO.builder()
                .positionName(positionCategory)
                .question(selected.getQuestion())
                .tips(selected.getTips())
                .build();
    }

    /**
     * 构建评分prompt
     */
    private String buildEvaluatePrompt(String question, String answer, String positionCategory) {
        return "请对以下公务员面试回答进行评分。\n\n" +
                "题目：" + question + "\n\n" +
                "考生回答：" + answer + "\n\n" +
                "岗位类别：" + (positionCategory != null ? positionCategory : "综合管理") + "\n\n" +
                "评分维度及权重：\n" +
                "1. 审题准确性（20%）：是否准确理解题目要求\n" +
                "2. 逻辑结构（20%）：回答层次是否清晰，逻辑是否严密\n" +
                "3. 内容充实度（20%）：论据是否充分，对策是否可行\n" +
                "4. 岗位匹配度（15%）：是否体现岗位所需的素养\n" +
                "5. 表达规范性（15%）：语言表达是否规范流畅\n" +
                "6. 应变创新（10%）：是否有创新性思维和灵活应变\n\n" +
                "请按以下JSON格式输出评分结果（每项满分100分）：\n" +
                "{\n" +
                "  \"dimensions\": {\n" +
                "    \"审题准确性\": 85,\n" +
                "    \"逻辑结构\": 80,\n" +
                "    \"内容充实度\": 75,\n" +
                "    \"岗位匹配度\": 80,\n" +
                "    \"表达规范性\": 78,\n" +
                "    \"应变创新\": 70\n" +
                "  },\n" +
                "  \"totalScore\": 78,\n" +
                "  \"report\": \"综合评语...\",\n" +
                "  \"followUp\": \"追问问题...\"\n" +
                "}";
    }

    /**
     * 解析DeepSeek评分结果
     */
    private InterviewResultDTO parseEvaluateResult(String json, InterviewEvaluateRequest req) {
        try {
            JsonNode root = objectMapper.readTree(json);

            // 解析dimensions
            Map<String, Integer> dimensions = new LinkedHashMap<>();
            JsonNode dims = root.get("dimensions");
            if (dims != null) {
                Iterator<String> fieldNames = dims.fieldNames();
                while (fieldNames.hasNext()) {
                    String key = fieldNames.next();
                    dimensions.put(key, dims.get(key).asInt());
                }
            }

            int totalScore = root.has("totalScore") ? root.get("totalScore").asInt() : 0;
            String report = root.has("report") ? root.get("report").asText() : "";
            String followUp = root.has("followUp") ? root.get("followUp").asText() : "";

            return InterviewResultDTO.builder()
                    .positionName(req.getPositionCategory())
                    .question(req.getQuestion())
                    .score(totalScore)
                    .dimensions(dimensions)
                    .followUp(followUp)
                    .report(report)
                    .build();
        } catch (Exception e) {
            log.error("解析评分结果失败: {}", e.getMessage());
            return fallbackEvaluate(req);
        }
    }

    /**
     * 降级规则评分 - 参考ragService.js中的evaluateInterview函数逻辑
     */
    private InterviewResultDTO fallbackEvaluate(InterviewEvaluateRequest req) {
        String answer = req.getAnswer() != null ? req.getAnswer() : "";
        int length = answer.length();

        // 结构词加分
        boolean hasStructureWords = answer.matches(".*(首先|其次|再次|最后|第一|第二|第三).*");
        int structureBonus = hasStructureWords ? 12 : 4;

        // 公共服务关键词加分
        boolean hasPublicValueWords = answer.matches(".*(群众|服务|依法|效率|公平|责任|沟通).*");
        int publicValueBonus = hasPublicValueWords ? 12 : 5;

        // 内容长度分
        int contentScore = Math.min(30, length / 8);

        // 总分
        int totalScore = Math.min(96, 45 + structureBonus + publicValueBonus + contentScore);

        // 各维度得分
        Map<String, Integer> dimensions = new LinkedHashMap<>();
        dimensions.put("审题准确性", Math.min(95, totalScore + 2));
        dimensions.put("逻辑结构", Math.min(95, 58 + structureBonus * 3));
        dimensions.put("内容充实度", Math.min(95, 55 + contentScore));
        dimensions.put("岗位匹配度", Math.min(95, 60 + publicValueBonus * 2));
        dimensions.put("表达规范性", Math.min(95, totalScore - 3));
        dimensions.put("应变创新", Math.min(85, totalScore - 5));

        // 评估报告
        String report = totalScore >= 80
                ? "回答结构较完整，能够体现公共服务意识。建议继续补充具体措施和结果反馈机制。"
                : "回答具备基本方向，但层次和细节不足。建议使用\"表态、分析、措施、总结\"的结构展开。";

        // 追问
        String followUp = "如果群众对处理结果仍不满意，你会如何进一步沟通并形成闭环？";

        return InterviewResultDTO.builder()
                .positionName(req.getPositionCategory())
                .question(req.getQuestion())
                .score(totalScore)
                .dimensions(dimensions)
                .followUp(followUp)
                .report(report)
                .build();
    }

    /**
     * 保存面试记录到数据库
     */
    private void saveInterviewRecord(InterviewEvaluateRequest req, InterviewResultDTO result) {
        try {
            InterviewRecord record = new InterviewRecord();
            record.setUserId(SecurityUtils.getCurrentUserId());
            record.setPositionCategory(req.getPositionCategory());
            record.setQuestion(req.getQuestion());
            record.setAnswer(req.getAnswer());
            record.setFollowup(result.getFollowUp());
            record.setScore(BigDecimal.valueOf(result.getScore()));
            record.setReport(result.getReport());

            // 将dimensions map转为JSON字符串存储
            try {
                record.setDimensions(objectMapper.writeValueAsString(result.getDimensions()));
            } catch (Exception e) {
                log.warn("维度数据序列化失败", e);
                record.setDimensions("{}");
            }

            record.setCreateTime(LocalDateTime.now());
            interviewRecordMapper.insert(record);
            log.info("面试记录已保存: userId={}, id={}", record.getUserId(), record.getId());
        } catch (Exception e) {
            log.error("保存面试记录失败: userId={}, score={}, question={}",
                    SecurityUtils.getCurrentUserId(), result.getScore(),
                    req.getQuestion() != null ? req.getQuestion().substring(0, Math.min(50, req.getQuestion().length())) : "null", e);
        }
    }

    /**
     * 预设题目内部类
     */
    private static class PresetQuestion {
        private final String question;
        private final List<String> tips;

        public PresetQuestion(String question, List<String> tips) {
            this.question = question;
            this.tips = tips;
        }

        public String getQuestion() {
            return question;
        }

        public List<String> getTips() {
            return tips;
        }
    }
}
