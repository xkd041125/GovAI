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
     * 构建生成题目的prompt（强化版——确保生成公务员面试题）
     */
    private String buildGenerateQuestionPrompt(String positionCategory) {
        return "【重要指示】你正在为浙江省公务员录用面试出题。请严格生成一道公务员结构化面试题。\n\n"
                + "岗位类别：" + positionCategory + "\n\n"
                + "要求：\n"
                + "1. 题目必须是公务员面试场景：政府工作、公共服务、政策执行、基层治理、群众工作等\n"
                + "2. 考察能力：综合分析、组织协调、应急处突、人际沟通、岗位认知\n"
                + "3. 绝对不能生成编程、技术开发、IT类问题\n"
                + "4. 题目要体现浙江特色（共同富裕示范区、数字化改革、最多跑一次、千万工程等）\n\n"
                + "请以JSON格式返回：\n"
                + "{\n"
                + "  \"question\": \"面试题目（必须与公务员工作直接相关）\",\n"
                + "  \"tips\": [\"答题提示1\", \"答题提示2\", \"答题提示3\"]\n"
                + "}";
    }

    /**
     * 解析DeepSeek生成的题目，并验证是否为有效的公务员面试题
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

            // 验证：题目中是否包含编程/IT关键词，如果是则回退到预设题库
            if (question.contains("编程") || question.contains("代码") || question.contains("Git")
                    || question.contains("软件") || question.contains("开发")
                    || question.contains("debug") || question.contains("程序员")
                    || question.contains("算法") || question.contains("框架")) {
                log.warn("AI生成了非公务员面试题，回退到预设题库: question={}", question);
                return fallbackQuestion(positionCategory);
            }

            // 验证：题目是否太短（<10字）
            if (question.length() < 10) {
                log.warn("AI生成的题目过短，回退到预设题库: question={}", question);
                return fallbackQuestion(positionCategory);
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
     * 构建评分prompt（改进版——要求差异化评分）
     */
    private String buildEvaluatePrompt(String question, String answer, String positionCategory) {
        return "【重要指示】你是一位严格的浙江省公务员面试考官。请基于回答的实际质量进行真实评分，" +
                "不要给出中庸分数。优秀的回答应该得高分，薄弱回答应该得低分。\n\n" +
                "题目：" + question + "\n\n" +
                "考生回答：" + answer + "\n\n" +
                "岗位类别：" + (positionCategory != null ? positionCategory : "综合管理") + "\n\n" +
                "评分规则（每项0-100分，请严格根据回答质量打分）：\n" +
                "1. 审题准确性（权重20%）：是否准确把握题目核心，理解命题意图\n" +
                "   - 优秀(85-95)：精准把握所有要点\n" +
                "   - 良好(70-84)：基本准确，少量遗漏\n" +
                "   - 一般(50-69)：部分偏题\n" +
                "   - 较差(30-49)：严重偏题\n" +
                "2. 逻辑结构（权重20%）：条理是否清晰，层次是否分明\n" +
                "   - 优秀(85-95)：结构严谨，层层递进\n" +
                "   - 良好(70-84)：有一定结构\n" +
                "   - 一般(50-69)：结构松散\n" +
                "   - 较差(30-49)：逻辑混乱\n" +
                "3. 内容充实度（权重20%）：论据是否充分，措施是否具体可行\n" +
                "   - 优秀(85-95)：论据充分，有具体案例和数据支撑\n" +
                "   - 良好(70-84)：有一定论据\n" +
                "   - 一般(50-69)：内容单薄\n" +
                "   - 较差(30-49)：空洞无物\n" +
                "4. 岗位匹配度（权重15%）：是否体现公共服务意识和岗位素养\n" +
                "5. 表达规范性（权重15%）：语言是否规范、流畅、专业\n" +
                "6. 应变创新（权重10%）：是否有创新见解和灵活思维\n\n" +
                "CRITICAL: 请根据回答的真实质量严格打分，优秀回答总分应在80-95，一般回答60-79，" +
                "薄弱回答40-59，很差回答30-39。不要所有人都给70-80分！\n\n" +
                "请严格按照JSON格式输出：\n" +
                "{\n" +
                "  \"dimensions\": {\n" +
                "    \"审题准确性\": <int>,\n" +
                "    \"逻辑结构\": <int>,\n" +
                "    \"内容充实度\": <int>,\n" +
                "    \"岗位匹配度\": <int>,\n" +
                "    \"表达规范性\": <int>,\n" +
                "    \"应变创新\": <int>\n" +
                "  },\n" +
                "  \"totalScore\": <int 总分>,\n" +
                "  \"report\": \"<综合评语，指出优点和不足>\",\n" +
                "  \"followUp\": \"<针对性追问>\"\n" +
                "}";
    }

    /** 预期的评分维度名称 */
    private static final Set<String> EXPECTED_DIMENSIONS = Set.of(
            "审题准确性", "逻辑结构", "内容充实度", "岗位匹配度", "表达规范性", "应变创新"
    );

    /**
     * 解析DeepSeek评分结果（含维度验证）
     */
    private InterviewResultDTO parseEvaluateResult(String json, InterviewEvaluateRequest req) {
        try {
            JsonNode root = objectMapper.readTree(json);

            // 解析dimensions
            Map<String, Integer> dimensions = new LinkedHashMap<>();
            JsonNode dims = root.get("dimensions");
            boolean dimsValid = false;
            if (dims != null) {
                Iterator<String> fieldNames = dims.fieldNames();
                while (fieldNames.hasNext()) {
                    String key = fieldNames.next();
                    dimensions.put(key, dims.get(key).asInt());
                }
                // 验证维度名称是否匹配预期（至少4个匹配才认为有效）
                long matchCount = dimensions.keySet().stream()
                        .filter(EXPECTED_DIMENSIONS::contains)
                        .count();
                dimsValid = matchCount >= 4;
            }

            // 如果AI返回了错误的维度（如教师评价维度），回退到规则评分
            if (!dimsValid) {
                log.warn("DeepSeek返回了非预期的评分维度: {}，回退规则评分", dimensions.keySet());
                return fallbackEvaluate(req);
            }

            int totalScore = root.has("totalScore") ? root.get("totalScore").asInt() : 0;

            // 验证总分是否在合理范围
            if (totalScore < 20 || totalScore > 98) {
                log.warn("DeepSeek评分异常: totalScore={}，回退规则评分", totalScore);
                return fallbackEvaluate(req);
            }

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
     * 降级规则评分 — 基于多维度NLP启发式算法
     *
     * 在AI服务不可用时，使用基于文本分析规则进行结构化评分。
     * 评分维度与AI评分保持一致，权重参考公务员面试评分标准。
     */
    private InterviewResultDTO fallbackEvaluate(InterviewEvaluateRequest req) {
        String answer = req.getAnswer() != null ? req.getAnswer().trim() : "";
        String question = req.getQuestion() != null ? req.getQuestion() : "";

        // ========== 1. 提取题目的关键词（用于审题准确性判断） ==========
        List<String> questionKeywords = extractQuestionKeywords(question);

        // ========== 2. 分析回答内容 ==========
        int length = answer.length();
        int sentenceCount = countSentences(answer);

        // 2a. 审题准确性：回答中覆盖了多少题目关键词
        int keywordHits = 0;
        for (String kw : questionKeywords) {
            if (answer.contains(kw)) keywordHits++;
        }
        double keywordCoverage = questionKeywords.isEmpty() ? 0.7
                : (double) keywordHits / questionKeywords.size();
        int topicAccuracy = (int) Math.min(95, 50 + keywordCoverage * 45);

        // 2b. 逻辑结构：结构化词汇 + 段落层次
        boolean hasStructure1 = matches(answer, "(首先|其次|再次|最后|第一|第二|第三|第四)");
        boolean hasStructure2 = matches(answer, "(因为|所以|因此|由于|导致|从而)");
        boolean hasStructure3 = matches(answer, "(总之|综上所述|总而言之|概括|归纳)");
        boolean hasStructure4 = matches(answer, "(一方面|另一方面|不仅|而且|同时|此外)");
        int structureCount = (hasStructure1 ? 1 : 0) + (hasStructure2 ? 1 : 0)
                + (hasStructure3 ? 1 : 0) + (hasStructure4 ? 1 : 0);

        // 段落结构加分
        boolean hasParagraphs = answer.contains("\n") || answer.contains("。\n");
        int logicStructure = Math.min(95, 45 + structureCount * 12 + (hasParagraphs ? 8 : 0));

        // 2c. 内容充实度：长度 + 句子复杂度 + 具体措施
        int lengthScore = Math.min(25, length / 12);
        double avgSentenceLength = sentenceCount > 0 ? (double) length / sentenceCount : 0;
        int complexityScore = (avgSentenceLength > 30) ? 15 : (avgSentenceLength > 15 ? 10 : 5);

        // 是否有具体措施/对策（"措施"、"方案"、"建议"、"加强"、"完善"等）
        boolean hasMeasures = matches(answer,
                "(措施|方案|建议|对策|办法|途径|加强|完善|推进|建立|健全|优化|提升|强化|落实|执行)");
        // 是否有案例/举例
        boolean hasExamples = matches(answer, "(例如|比如|举例|譬如|以.*为例|如.*所示)");
        // 是否有数据/量化
        boolean hasData = matches(answer, "(\\d+%|百分之|\\d+个|\\d+项|\\d+人|\\d+万)");
        int contentRichness = Math.min(95, 40 + lengthScore + complexityScore
                + (hasMeasures ? 10 : 0) + (hasExamples ? 8 : 0) + (hasData ? 7 : 0));

        // 2d. 岗位匹配度：公共服务意识 + 政务用语
        boolean hasPublicService = matches(answer,
                "(群众|人民|服务|基层|民生|百姓|公众|社会|集体)");
        boolean hasLawAwareness = matches(answer,
                "(依法|法律|法规|政策|制度|规定|条例|规范|合法)");
        boolean hasResponsibility = matches(answer,
                "(责任|担当|使命|职责|义务|负责|承担|承诺)");
        boolean hasFairness = matches(answer,
                "(公平|公正|公开|透明|廉洁|廉政|监督|制约)");
        boolean hasEfficiency = matches(answer,
                "(效率|高效|便捷|简化|优化|创新|改革|改进)");
        boolean hasCommunication = matches(answer,
                "(沟通|协调|协作|配合|团队|合作|协商|调解)");

        int govAwarenessScore = (hasPublicService ? 15 : 5) + (hasLawAwareness ? 12 : 4)
                + (hasResponsibility ? 12 : 4) + (hasFairness ? 10 : 3)
                + (hasEfficiency ? 8 : 3) + (hasCommunication ? 8 : 3);
        int positionMatch = Math.min(95, 35 + govAwarenessScore);

        // 2e. 表达规范性：完整句子占比、语言流畅度
        boolean tooShort = length < 30;
        boolean hasFragments = sentenceCount > 0 && avgSentenceLength < 8;
        boolean hasRepetition = matches(answer, "(.)\\1{4,}"); // 重复字符
        int expressionScore;
        if (tooShort) {
            expressionScore = 30;
        } else if (hasFragments && hasRepetition) {
            expressionScore = 50;
        } else if (hasFragments || hasRepetition) {
            expressionScore = 65;
        } else {
            expressionScore = Math.min(95, 60 + Math.min(25, sentenceCount));
        }

        // 2f. 应变创新：创新思维 + 多角度分析
        boolean hasInnovation = matches(answer,
                "(创新|突破|新模式|新思路|新方法|互联网|数字化|智能化|大数据|AI|人工智能)");
        boolean hasMultiAngle = matches(answer,
                "(从.*角度看|从.*层面|从.*方面|宏观|微观|短期|长期|内外|利弊|优劣)");
        boolean hasReflection = matches(answer,
                "(反思|总结|经验|教训|不足|改进|提升空间|完善方向)");
        int innovationScore = Math.min(85, 35 + (hasInnovation ? 18 : 6)
                + (hasMultiAngle ? 15 : 5) + (hasReflection ? 12 : 5));

        // ========== 3. 加权计算总分 ==========
        double totalScore = topicAccuracy * 0.20
                + logicStructure * 0.20
                + contentRichness * 0.20
                + positionMatch * 0.15
                + expressionScore * 0.15
                + innovationScore * 0.10;

        int finalScore = (int) Math.round(Math.min(96, Math.max(25, totalScore)));

        // ========== 4. 构建维度得分 ==========
        Map<String, Integer> dimensions = new LinkedHashMap<>();
        dimensions.put("审题准确性", topicAccuracy);
        dimensions.put("逻辑结构", logicStructure);
        dimensions.put("内容充实度", contentRichness);
        dimensions.put("岗位匹配度", positionMatch);
        dimensions.put("表达规范性", expressionScore);
        dimensions.put("应变创新", innovationScore);

        // ========== 5. 生成评语 ==========
        String report = generateReport(finalScore, topicAccuracy, logicStructure,
                contentRichness, positionMatch, expressionScore, innovationScore,
                hasMeasures, length, keywordHits, questionKeywords.size());

        // ========== 6. 生成个性化追问 ==========
        String followUp = generateSmartFollowup(topicAccuracy, logicStructure,
                contentRichness, positionMatch, expressionScore, innovationScore,
                question, hasMeasures, hasExamples);

        return InterviewResultDTO.builder()
                .positionName(req.getPositionCategory())
                .question(req.getQuestion())
                .score(finalScore)
                .dimensions(dimensions)
                .followUp(followUp)
                .report(report)
                .build();
    }

    // ========== 辅助方法 ==========

    /** 简单的正则匹配 */
    private boolean matches(String text, String regex) {
        return text != null && java.util.regex.Pattern.compile(regex).matcher(text).find();
    }

    /** 计算句子数（按句号、问号、感叹号、分号分割） */
    private int countSentences(String text) {
        if (text == null || text.isEmpty()) return 0;
        return text.split("[。！？；]").length;
    }

    /** 从题目中提取关键词 */
    private List<String> extractQuestionKeywords(String question) {
        if (question == null || question.isEmpty()) return Collections.emptyList();
        List<String> keywords = new ArrayList<>();
        // 按标点分词，过滤短词
        for (String token : question.split("[，。！？、；：\\s]+")) {
            if (token.length() >= 2 && token.length() <= 10
                    && !token.matches("^(的|了|在|是|吗|呢|吧|啊|哦|嗯|可以|什么|怎么|哪些|哪个|如何|请问|能否|是否|你认为|你会|你会如何|请你|请|谈谈|说说|结合)$")) {
                keywords.add(token);
            }
        }
        return keywords;
    }

    /** 生成个性化评语 */
    private String generateReport(int total, int topic, int logic, int content,
                                   int position, int expression, int innovation,
                                   boolean hasMeasures, int length,
                                   int keywordHits, int totalKeywords) {
        StringBuilder sb = new StringBuilder();

        if (total >= 85) {
            sb.append("表现优秀！");
        } else if (total >= 70) {
            sb.append("表现良好，仍有提升空间。");
        } else if (total >= 55) {
            sb.append("表现一般，需要在多个方面加强。");
        } else {
            sb.append("回答较薄弱，建议从基础做起。");
        }

        // 针对性建议
        List<String> weakAreas = new ArrayList<>();
        if (topic < 65) weakAreas.add("审题准确性（建议先复述题目要点再作答）");
        if (logic < 65) weakAreas.add("逻辑结构（建议使用「首先…其次…最后」组织内容）");
        if (content < 65) weakAreas.add("内容充实度（建议增加具体措施和案例）");
        if (position < 65) weakAreas.add("岗位匹配度（建议结合公共服务理念作答）");
        if (expression < 65) weakAreas.add("表达规范性（建议使用完整句子，避免口语化）");
        if (innovation < 60) weakAreas.add("应变创新（建议展示多角度思考和创新意识）");

        if (!weakAreas.isEmpty()) {
            sb.append("需重点提升：");
            sb.append(String.join("；", weakAreas.subList(0, Math.min(3, weakAreas.size()))));
            sb.append("。");
        }

        // 亮点
        if (hasMeasures) sb.append("能够提出具体措施，展现了一定的问题解决能力。");
        if (length < 50) sb.append("回答篇幅过短，建议进一步展开论述。");

        if (totalKeywords > 0 && keywordHits < totalKeywords / 2) {
            sb.append("请注意紧扣题目要点作答。");
        }

        return sb.toString();
    }

    /** 生成智能追问 */
    private String generateSmartFollowup(int topic, int logic, int content,
                                          int position, int expression, int innovation,
                                          String question, boolean hasMeasures, boolean hasExamples) {
        // 找到最薄弱的维度，生成针对性追问
        int minScore = Math.min(Math.min(topic, logic),
                Math.min(Math.min(content, position),
                        Math.min(expression, innovation)));

        if (!hasMeasures && !hasExamples) {
            return "能否结合具体案例，说明你会采取哪些具体措施来落实这项工作？";
        } else if (minScore == topic) {
            return "能否更准确地概括一下该问题的核心要点？";
        } else if (minScore == logic) {
            return "能否用更清晰的逻辑重新梳理你的思路？";
        } else if (minScore == content) {
            return "请进一步展开，补充更多具体的实施细节或数据支撑。";
        } else if (minScore == position) {
            return "从公务员的职责和公共服务理念出发，你认为最关键的素质是什么？";
        } else if (minScore == expression) {
            return "请用更规范、更专业的语言重新表述你的核心观点。";
        } else if (minScore == innovation) {
            return "如果条件发生变化（比如预算减少或人员不足），你会如何调整方案？";
        } else {
            return "如果群众对处理结果仍不满意，你会如何进一步沟通并形成闭环？";
        }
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
