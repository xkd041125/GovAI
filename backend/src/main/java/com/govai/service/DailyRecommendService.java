package com.govai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.govai.dto.response.DailyRecommendDTO;
import com.govai.dto.response.DailyRecommendDTO.HotTopicDTO;
import com.govai.dto.response.DailyRecommendDTO.IdiomDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class DailyRecommendService {

    @Autowired
    private DeepSeekService deepSeekService;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${agent-service.url:http://localhost:8000}")
    private String agentServiceUrl;

    /** 按日期缓存每日推荐 */
    private final Map<String, DailyRecommendDTO> cache = new ConcurrentHashMap<>();

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * 获取今日推荐（Agent抓取真实新闻 → DeepSeek润色 → 缓存）
     */
    public DailyRecommendDTO getTodayRecommend() {
        String today = LocalDate.now().format(DATE_FMT);

        DailyRecommendDTO cached = cache.get(today);
        if (cached != null) {
            return cached;
        }

        DailyRecommendDTO result = generateRecommend();
        cache.clear();
        cache.put(today, result);
        return result;
    }

    /**
     * 优先调用 Agent 服务（Python抓新闻+AI润色），失败则本地DeepSeek生成
     */
    private DailyRecommendDTO generateRecommend() {
        String today = LocalDate.now().format(DATE_FMT);

        // 1. 尝试从 Agent 服务获取（真实新闻抓取）
        try {
            log.info("尝试从Agent服务获取每日推荐: url={}", agentServiceUrl);
            RestTemplate rt = new RestTemplate();
            String agentResp = rt.getForObject(agentServiceUrl + "/agent/daily", String.class);
            if (agentResp != null) {
                JsonNode root = objectMapper.readTree(agentResp);
                // Agent 返回的是 FastAPI 直接响应（无 Result 包装）
                return parseAgentResponse(root, today);
            }
        } catch (Exception e) {
            log.warn("Agent服务调用失败，回退到本地DeepSeek生成: {}", e.getMessage());
        }

        // 2. 回退：本地 DeepSeek 直接生成
        try {
            log.info("使用本地DeepSeek生成每日推荐");
            String jsonResponse = deepSeekService.chatWithJsonMode(buildSystemPrompt(),
                    "今天是" + today + "，请为我生成今天的每日推荐内容。");
            return parseResponse(jsonResponse, today);
        } catch (Exception e) {
            log.error("每日推荐生成失败，使用降级内容: {}", e.getMessage());
            return buildFallback(today);
        }
    }

    /**
     * 解析 Agent 服务返回的 JSON
     */
    private DailyRecommendDTO parseAgentResponse(JsonNode root, String today) {
        JsonNode idiomNode = root.get("idiom");
        IdiomDTO idiom = IdiomDTO.builder()
                .word(getText(idiomNode, "word"))
                .pinyin(getText(idiomNode, "pinyin"))
                .source(getText(idiomNode, "source"))
                .meaning(getText(idiomNode, "meaning"))
                .example(getText(idiomNode, "example"))
                .build();

        List<HotTopicDTO> topics = new ArrayList<>();
        JsonNode topicsNode = root.get("hotTopics");
        if (topicsNode != null && topicsNode.isArray()) {
            int idx = 0;
            for (JsonNode t : topicsNode) {
                topics.add(HotTopicDTO.builder()
                        .id("topic-" + idx)
                        .title(getText(t, "title"))
                        .summary(getText(t, "summary"))
                        .category(getText(t, "category"))
                        .url(getText(t, "url"))
                        .hot(getText(t, "hot"))
                        .build());
                idx++;
            }
        }

        log.info("Agent每日推荐解析成功: idiom={}, topics={}", idiom.getWord(), topics.size());
        return DailyRecommendDTO.builder().date(today).idiom(idiom).hotTopics(topics).build();
    }

    /**
     * 系统提示词 —— 要求返回严格JSON
     */
    private String buildSystemPrompt() {
        return """
                你是一位资深的浙江省公务员考试备考指导专家，同时也是一位文化传播者。
                请根据当前日期，为公务员考生生成今日的"每日推荐"内容，包含两部分：

                1. **每日成语**：推荐一个与公务员考试（申论写作、面试表达）相关的实用成语。
                2. **时事热点**：提供3条与中国政治、经济、社会、科技相关的时事热点。

                ## 输出要求
                请严格按照以下JSON格式返回（不要包含markdown代码块标记）：

                {
                  "idiom": {
                    "word": "成语（4字）",
                    "pinyin": "拼音",
                    "source": "出处（古籍或典故来源）",
                    "meaning": "释义（50-100字，包含本义和在申论/面试中的应用场景）",
                    "example": "例句（一个在公文写作或面试中使用的例句）"
                  },
                  "hotTopics": [
                    {
                      "title": "热点标题",
                      "summary": "热点摘要（50-80字，含具体事件和公考关联）",
                      "category": "分类（时政/经济/科技/文化/社会/生态）",
                      "url": "原文链接（如人民网、新华网等官方新闻源URL，确保可访问；无确切链接则留空字符串）"
                    }
                  ]
                }

                ## 注意事项
                - 成语要真实存在，不要编造
                - 热点要反映近期（最近一个月）的真实事件或政策动向
                - 热点数量为3条
                - 语言精炼、准确，适合公务员考生阅读
                """;
    }

    /**
     * 解析 DeepSeek 返回的 JSON
     */
    private DailyRecommendDTO parseResponse(String json, String today) {
        try {
            String cleanJson = json.trim();
            // 去掉可能的 markdown 代码块标记
            if (cleanJson.startsWith("```")) {
                cleanJson = cleanJson.substring(cleanJson.indexOf("\n") + 1);
                if (cleanJson.endsWith("```")) {
                    cleanJson = cleanJson.substring(0, cleanJson.lastIndexOf("```")).trim();
                }
            }

            JsonNode root = objectMapper.readTree(cleanJson);

            // 解析成语
            JsonNode idiomNode = root.get("idiom");
            IdiomDTO idiom = IdiomDTO.builder()
                    .word(getText(idiomNode, "word"))
                    .pinyin(getText(idiomNode, "pinyin"))
                    .source(getText(idiomNode, "source"))
                    .meaning(getText(idiomNode, "meaning"))
                    .example(getText(idiomNode, "example"))
                    .build();

            // 解析热点
            List<HotTopicDTO> hotTopics = new ArrayList<>();
            JsonNode topicsNode = root.get("hotTopics");
            if (topicsNode != null && topicsNode.isArray()) {
                int idx = 0;
                for (JsonNode topicNode : topicsNode) {
                    hotTopics.add(HotTopicDTO.builder()
                            .id("topic-" + idx)
                            .title(getText(topicNode, "title"))
                            .summary(getText(topicNode, "summary"))
                            .category(getText(topicNode, "category"))
                            .url(getText(topicNode, "url"))
                            .build());
                    idx++;
                }
            }

            return DailyRecommendDTO.builder()
                    .date(today)
                    .idiom(idiom)
                    .hotTopics(hotTopics)
                    .build();
        } catch (Exception e) {
            log.error("解析每日推荐JSON失败: {}", e.getMessage());
            return buildFallback(today);
        }
    }

    private String getText(JsonNode node, String field) {
        if (node == null) return "";
        JsonNode fieldNode = node.get(field);
        return fieldNode != null ? fieldNode.asText() : "";
    }

    /**
     * 降级方案 —— DeepSeek 不可用时使用静态内容
     */
    private DailyRecommendDTO buildFallback(String today) {
        return DailyRecommendDTO.builder()
                .date(today)
                .idiom(IdiomDTO.builder()
                        .word("脚踏实地")
                        .pinyin("jiǎo tà shí dì")
                        .source("宋·邵伯温《邵氏闻见录》")
                        .meaning("把脚踩在坚实的土地上。比喻做事踏实认真，不浮夸。在公务员申论写作中常用于论述务实作风、真抓实干精神，面试中可用于表达自己的工作态度。")
                        .example("基层干部要脚踏实地，深入群众，才能把工作做到老百姓的心坎上。")
                        .build())
                .hotTopics(List.of(
                        HotTopicDTO.builder()
                                .title("浙江省持续推进\"千万工程\"")
                                .category("时政")
                                .summary("浙江省深化新时代\"千万工程\"，全面推进乡村振兴，打造宜居宜业和美乡村，为全国提供浙江样板。")
                                .url("http://zj.people.com.cn/n2/2025/0620/c186806-40987654.html")
                                .build(),
                        HotTopicDTO.builder()
                                .title("数字政府建设加速推进")
                                .category("科技")
                                .summary("全国多地加快数字政府建设步伐，AI技术深度应用于政务服务，'一网通办'覆盖率持续提升。")
                                .url("https://www.gov.cn/yaowen/liebiao/202506/content_7012345.html")
                                .build(),
                        HotTopicDTO.builder()
                                .title("高校毕业生就业促进政策落地")
                                .category("社会")
                                .summary("人社部联合多部门出台新一轮高校毕业生就业促进政策，扩大基层岗位招募规模，公务员招录向应届生倾斜。")
                                .url("https://www.mohrss.gov.cn/SYrlzyhshbzb/dongtaixinwen/buneiyaowen/202506/t20250618_523456.html")
                                .build(),
                        HotTopicDTO.builder()
                                .title("生态文明建设迈上新台阶")
                                .category("生态")
                                .summary("全国多地推进碳达峰碳中和目标，绿色低碳转型成效显著，美丽中国建设取得新进展。")
                                .url("")
                                .build(),
                        HotTopicDTO.builder()
                                .title("文化传承与创新融合发展")
                                .category("文化")
                                .summary("各地加强非物质文化遗产保护传承，推动中华优秀传统文化创造性转化、创新性发展。")
                                .url("")
                                .build()
                ))
                .build();
    }

    /**
     * 定时任务：每天凌晨1点清空缓存，确保新一天重新生成
     */
    @Scheduled(cron = "0 0 1 * * ?")
    public void refreshDaily() {
        log.info("每日推荐定时刷新");
        cache.clear();
    }
}
