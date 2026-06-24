-- =====================================================
-- GovAI 数据库初始化（MySQL 8.x, utf8mb4）
-- 执行前确保: ALTER DATABASE govai CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- =====================================================

SET NAMES utf8mb4;
SET CHARACTER SET utf8mb4;

DROP TABLE IF EXISTS rag_chunk;
DROP TABLE IF EXISTS policy_document;
DROP TABLE IF EXISTS interview_record;
DROP TABLE IF EXISTS wrong_question;
DROP TABLE IF EXISTS question;
DROP TABLE IF EXISTS position_history;
DROP TABLE IF EXISTS position;
DROP TABLE IF EXISTS user;

-- =====================================================
-- 1. user
-- =====================================================
CREATE TABLE user (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(50) NOT NULL UNIQUE,
    password        VARCHAR(255) NOT NULL,
    phone           VARCHAR(20),
    real_name       VARCHAR(50),
    avatar_url      VARCHAR(255),
    major           VARCHAR(100),
    education       VARCHAR(20),
    political_status VARCHAR(20),
    english_level   VARCHAR(20),
    grassroots_exp  TINYINT DEFAULT 0,
    target_city     VARCHAR(50),
    target_category VARCHAR(50),
    role            VARCHAR(20) NOT NULL DEFAULT 'USER',
    enabled         TINYINT NOT NULL DEFAULT 1,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO user (id, username, password, real_name, major, education, political_status, english_level, target_city, target_category, role) VALUES
(1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh', '管理员', '计算机科学与技术', '硕士', '中共党员', 'CET-6', '杭州', '综合管理', 'ADMIN'),
(2, 'chen',  '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5Eh', '陈同学', '计算机科学与技术', '本科', '共青团员', 'CET-4', '杭州', '综合管理', 'USER');

-- =====================================================
-- 2. position
-- =====================================================
CREATE TABLE position (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    year                 INT NOT NULL,
    position_name        VARCHAR(200) NOT NULL,
    department           VARCHAR(200) NOT NULL,
    city                 VARCHAR(50) NOT NULL,
    category             VARCHAR(50),
    major_requirement    TEXT,
    education_requirement VARCHAR(100),
    political_requirement VARCHAR(50),
    english_requirement  VARCHAR(50),
    grassroots_required  TINYINT DEFAULT 0,
    recruit_num          INT DEFAULT 0,
    description          TEXT,
    remark               TEXT,
    is_active            TINYINT NOT NULL DEFAULT 1,
    create_time          DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time          DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO position (id, year, position_name, department, city, category, major_requirement, education_requirement, political_requirement, recruit_num, description) VALUES
(1,  2026, '数字政府建设一级科员', '杭州市数据资源管理局', '杭州', '综合管理', '计算机科学与技术,软件工程,网络工程,数据科学与大数据技术', '本科及以上', '不限', 2, '参与政务数据治理、数字化项目管理和公共数据平台建设。'),
(2,  2026, '基层综合执法一级科员', '宁波市鄞州区综合行政执法队', '宁波', '行政执法', '法学类,公共管理类,不限', '本科及以上', '不限', 4, '负责基层行政执法、群众协调和日常巡查工作。'),
(3,  2026, '信息安全管理一级科员', '温州市公安局', '温州', '公安技术', '信息安全,网络空间安全,计算机科学与技术', '本科及以上', '中共党员', 1, '承担网络安全监管、数据安全分析和技术支撑工作。'),
(4,  2026, '乡镇机关一级科员', '湖州市安吉县乡镇机关', '湖州', '基层治理', '不限', '本科及以上', '不限', 6, '从事基层治理、公共服务、乡村振兴和综合文字工作。'),
(5,  2026, '财政管理一级科员', '绍兴市财政局', '绍兴', '财政税务', '财政学,会计学,财务管理,审计学', '本科及以上', '不限', 2, '负责预算管理、绩效评价和财政资金监管。'),
(6,  2026, '大数据分析一级科员', '金华市统计局', '金华', '统计分析', '统计学,应用统计学,数据科学与大数据技术,计算机科学与技术', '本科及以上', '不限', 3, '参与统计调查、数据建模、经济运行分析和可视化报告制作。'),
(7,  2026, '综合文字一级科员', '杭州市委办公室', '杭州', '综合管理', '汉语言文学,新闻学,公共管理类', '本科及以上', '中共党员', 2, '负责综合文稿起草、信息报送和政策研究工作。'),
(8,  2026, '市场监管一级科员', '宁波市市场监督管理局', '宁波', '行政执法', '法学类,经济学类,工商管理类', '本科及以上', '不限', 3, '从事市场监管执法、消费者权益保护和行政审批工作。'),
(9,  2026, '医疗卫生管理一级科员', '温州市卫生健康委员会', '温州', '综合管理', '临床医学,预防医学,公共管理类', '本科及以上', '不限', 2, '负责医疗卫生政策制定、公共卫生管理和医改推进工作。'),
(10, 2026, '城市规划一级科员', '杭州市规划和自然资源局', '杭州', '综合管理', '城乡规划,建筑学,土地资源管理', '本科及以上', '不限', 2, '参与城市总体规划编制、用地审批和规划管理工作。'),
(11, 2026, '生态环境执法一级科员', '嘉兴市生态环境局', '嘉兴', '行政执法', '环境工程,化学,生态学,不限', '本科及以上', '不限', 2, '负责环境监察执法、污染源监管和环保督查工作。'),
(12, 2026, '交通运输管理一级科员', '金华市交通运输局', '金华', '综合管理', '交通运输,交通工程,物流管理', '本科及以上', '不限', 2, '从事交通规划、运输管理和智慧交通建设工作。'),
(13, 2026, '水利工程管理一级科员', '台州市水利局', '台州', '综合管理', '水利工程,水文与水资源工程,土木工程', '本科及以上', '不限', 1, '负责水利工程建设管理、防汛抗旱和水资源调度工作。'),
(14, 2026, '文化旅游推广一级科员', '绍兴市文化广电旅游局', '绍兴', '综合管理', '旅游管理,文化产业管理,市场营销', '本科及以上', '不限', 2, '从事文化旅游品牌推广、节庆活动策划和旅游市场监管。'),
(15, 2026, '农业农村管理一级科员', '湖州市农业农村局', '湖州', '基层治理', '农学,农业经济管理,不限', '本科及以上', '不限', 2, '负责乡村振兴、农业产业化和农村人居环境整治工作。'),
(16, 2026, '网络安全技术一级科员', '杭州市公安局', '杭州', '公安技术', '信息安全,网络空间安全,计算机科学与技术', '本科及以上', '中共党员', 2, '承担网络安全防护、网络犯罪侦查和技术支撑工作。'),
(17, 2026, '财务审计一级科员', '宁波市审计局', '宁波', '财政税务', '审计学,会计学,财务管理', '本科及以上', '不限', 1, '负责政府投资项目审计、财务收支审计和专项审计调查。'),
(18, 2026, '人事管理一级科员', '温州市人力资源和社会保障局', '温州', '综合管理', '人力资源管理,公共管理类,法学类', '本科及以上', '不限', 2, '从事公务员管理、人才引进和人事制度改革工作。'),
(19, 2026, '统计调查一级科员', '嘉兴市统计局', '嘉兴', '统计分析', '统计学,应用统计学,经济学,计算机科学与技术', '本科及以上', '不限', 1, '负责统计调查、数据分析、经济预测和统计报告编制。'),
(20, 2026, '应急管理一级科员', '台州市应急管理局', '台州', '综合管理', '安全工程,消防工程,应急管理,不限', '本科及以上', '不限', 2, '负责安全生产监管、应急指挥调度和防灾减灾工作。'),
(21, 2026, '经济发展一级科员', '绍兴市发展和改革委员会', '绍兴', '综合管理', '经济学类,金融学,统计学', '硕士及以上', '不限', 1, '从事宏观经济分析、产业发展规划和投资项目管理。'),
(22, 2026, '公安法医一级科员', '金华市公安局', '金华', '公安技术', '法医学,临床医学,基础医学', '本科及以上', '不限', 1, '承担法医学检验、伤情鉴定和物证分析工作。'),
(23, 2026, '新闻宣传一级科员', '杭州市委宣传部', '杭州', '综合管理', '新闻学,传播学,汉语言文学', '本科及以上', '中共党员', 1, '负责新闻发布、舆情引导、政务新媒体运营和对外宣传。'),
(24, 2026, '住房保障管理一级科员', '宁波市住房和城乡建设局', '宁波', '综合管理', '土木工程,建筑学,房地产开发与管理', '本科及以上', '不限', 2, '从事住房保障政策制定、棚户区改造和物业管理工作。'),
(25, 2026, '基层司法助理一级科员', '温州市瓯海区司法局', '温州', '行政执法', '法学类,不限', '本科及以上', '不限', 3, '负责人民调解、法律援助、社区矫正和普法宣传工作。'),
(26, 2026, '税务稽查一级科员', '浙江省税务局杭州分局', '杭州', '财政税务', '财政学,税收学,会计学,审计学', '本科及以上', '不限', 2, '负责税务稽查、纳税评估和涉税违法行为查处工作。'),
(27, 2026, '档案管理一级科员', '杭州市档案馆', '杭州', '综合管理', '档案学,图书馆学,信息管理与信息系统', '本科及以上', '不限', 1, '负责档案收集整理、数字化建设和档案利用服务。'),
(28, 2026, '工程质量监督一级科员', '宁波市建设工程质量安全管理总站', '宁波', '综合管理', '土木工程,工程管理,建筑学', '本科及以上', '不限', 2, '负责建设工程质量监督、安全生产检查和竣工验收管理。'),
(29, 2026, '残疾人服务一级科员', '温州市残疾人联合会', '温州', '基层治理', '社会工作,公共管理类,不限', '本科及以上', '不限', 1, '从事残疾人康复服务、就业帮扶和无障碍环境建设工作。'),
(30, 2026, '行政审批服务一级科员', '衢州市行政服务中心', '衢州', '综合管理', '不限', '本科及以上', '不限', 3, '负责行政审批事项受理、流程优化和政务服务标准化建设。');

-- =====================================================
-- 3. position_history (必须在 position INSERT 之后)
-- =====================================================
CREATE TABLE position_history (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    position_id   BIGINT NOT NULL,
    year          INT NOT NULL,
    apply_num     INT DEFAULT 0,
    recruit_num   INT DEFAULT 0,
    entry_score   DECIMAL(5,1),
    ratio         DECIMAL(6,1),
    create_time   DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (position_id) REFERENCES `position`(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 杭州历史数据 (2022-2026)
INSERT INTO position_history (id, position_id, year, apply_num, recruit_num, entry_score, ratio) VALUES
(1,  1,  2022, 148, 2, 132.5, 74.0),
(2,  1,  2025, 176, 2, 138.0, 88.0),
(3,  2,  2022, 245, 4, 129.0, 61.3),
(4,  2,  2025, 298, 4, 133.5, 74.5),
(5,  3,  2022, 54,  1, 131.0, 54.0),
(6,  3,  2025, 72,  1, 135.5, 72.0),
(7,  4,  2022, 312, 5, 127.0, 62.4),
(8,  4,  2025, 410, 6, 131.0, 68.3),
(9,  5,  2022, 98,  2, 133.0, 49.0),
(10, 5,  2025, 116, 2, 136.5, 58.0),
(11, 6,  2022, 132, 3, 131.0, 44.0),
(12, 6,  2025, 160, 3, 134.5, 53.3);

-- 年度汇总数据（杭州/宁波/温州三城，2022-2026）
INSERT INTO position_history (id, position_id, year, apply_num, recruit_num, entry_score, ratio) VALUES
(13, 7,  2022, 186, 2, 135.0, 93.0),
(14, 7,  2025, 210, 2, 139.0, 105.0),
(15, 8,  2022, 210, 3, 130.5, 70.0),
(16, 8,  2025, 265, 3, 134.0, 88.3),
(17, 9,  2022, 156, 2, 132.0, 78.0),
(18, 9,  2025, 182, 2, 136.0, 91.0),
(19, 10, 2022, 175, 2, 134.5, 87.5),
(20, 10, 2025, 198, 2, 138.5, 99.0);

-- =====================================================
-- 4. question
-- =====================================================
CREATE TABLE question (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    type        VARCHAR(50) NOT NULL,
    title       TEXT NOT NULL,
    option_a    VARCHAR(500),
    option_b    VARCHAR(500),
    option_c    VARCHAR(500),
    option_d    VARCHAR(500),
    option_e    VARCHAR(500),
    answer      VARCHAR(10) NOT NULL,
    analysis    TEXT,
    difficulty  TINYINT DEFAULT 1,
    tag         VARCHAR(100),
    is_active   TINYINT NOT NULL DEFAULT 1,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO question (id, type, title, option_a, option_b, option_c, option_d, answer, analysis, difficulty, tag) VALUES
-- 言语理解 (4题)
(1, '言语理解', '数字政府建设不是简单地把线下流程搬到线上，而是要通过数据共享和流程再造提升治理效能。最能概括这段话的是：',
 '数字政府重在技术堆叠', '数字政府应重视流程优化', '线下流程已经不重要', '数据共享会替代公共服务', 'B',
 '文段强调"不是简单搬到线上"，重点在"数据共享和流程再造"，因此选择B。', 1, '主旨概括'),
(2, '言语理解', '在基层治理中，既要注重制度的刚性约束，也要兼顾人文关怀的温度。以下最能体现这一观点的是：',
 '严格执法是唯一标准', '刚柔并济才能实现善治', '制度可以替代人情', '温度比制度更重要', 'B',
 '文中"既要...也要..."的并列结构说明两者兼顾，"刚柔并济"最符合。', 1, '意图推断'),
(3, '言语理解', '当前部分地方政府在推进数字化改革时出现了"重建设轻应用、重硬件轻数据"的倾向。作者对这种现象的态度是：',
 '赞赏', '批评', '中立', '乐观', 'B',
 '"重...轻..."的对比含有否定意味，作者对这种倾向持批评态度。', 2, '态度判断'),
(4, '言语理解', '文中"闭环管理"的含义最接近的是：',
 '一次性工作流程', '单向执行模式', '从部署到反馈的完整流程', '只有下达没有检查', 'C',
 '"闭环"指从开始到结束，再回到起点形成反馈循环，即"从部署到反馈的完整流程"。', 2, '词句理解'),

-- 判断推理 (4题)
(5, '判断推理', '所有通过资格复审的考生都提交了材料，小李提交了材料。因此可以推出：',
 '小李通过了资格复审', '小李可能通过资格复审', '提交材料的一定通过资格复审', '未提交材料也能通过资格复审', 'B',
 '由"通过复审->提交材料"不能反推"提交材料->通过复审"，只能说可能。', 1, '逻辑判断'),
(6, '判断推理', '定义：数字素养是指个人在使用数字工具进行信息获取、处理和沟通时所具备的态度、知识和能力。以下符合这一定义的是：',
 '会用手机刷短视频', '能用电脑写文档', '能运用数据分析平台辅助决策并评估数据可靠性', '会上网购物', 'C',
 'C选项体现了信息获取、处理和运用数字工具辅助决策的完整能力链。', 1, '定义判断'),
(7, '判断推理', '"公职人员之于群众，如同医生之于____"。应填入：',
 '药品', '患者', '医院', '疾病', 'B',
 '公职人员服务群众，医生服务患者。', 1, '类比推理'),
(8, '判断推理', '某单位有甲、乙、丙三个部门，已知：甲部门人数最多，乙部门人数不是最少，丙部门比乙部门少。可以推出：',
 '甲>乙>丙', '甲>丙>乙', '乙>甲>丙', '丙>甲>乙', 'A',
 '甲最多，乙不是最少（排除C），丙比乙少（排除D），所以甲>乙>丙。', 2, '排序推理'),

-- 数量关系 (3题)
(9, '数量关系', '一项工程，甲单独做需要12天完成，乙单独做需要18天完成。两人合作需要多少天完成？',
 '6天', '7.2天', '8天', '9天', 'B',
 '甲效率1/12，乙效率1/18，合作效率5/36，需36/5=7.2天。', 2, '工程问题'),
(10, '数量关系', '从杭州到宁波，高铁时速300公里需要40分钟。如果改乘时速200公里的动车，需要多少分钟？',
 '50分钟', '55分钟', '60分钟', '65分钟', 'C',
 '距离=300*(40/60)=200公里，时间=200/200=1小时=60分钟。', 2, '行程问题'),
(11, '数量关系', '某岗位报名人数180人，招录3人，则报录比为：',
 '30:1', '45:1', '60:1', '90:1', 'C',
 '报录比=报名人数/招录人数=180/3=60:1。', 1, '资料计算'),

-- 资料分析 (3题)
(12, '资料分析', '2025年某市招录公务员480人，2026年增长5%。2026年招录人数约为：',
 '490人', '500人', '504人', '520人', 'C',
 '480*(1+5%)=480*1.05=504人。', 1, '增长率计算'),
(13, '资料分析', '某岗位2024年报名120人录用2人，2025年报名156人录用2人，报录比增加了：',
 '10', '15', '18', '20', 'C',
 '24年报录比60，25年78，增加18。', 2, '增量计算'),
(14, '资料分析', '杭州某岗位两年间报名人数从200增长到260，年均复合增长率约为：',
 '10%', '14%', '20%', '30%', 'B',
 '260/200=1.3，开方≈1.14，增长率约14%。', 3, '复合增长'),

-- 常识判断 (5题)
(15, '常识判断', '根据《公务员法》，公务员录用考试采取哪种方式进行？',
 '仅笔试', '仅面试', '公开考试', '推荐制', 'C',
 '《公务员法》规定公务员录用采取公开考试、严格考察、平等竞争、择优录取的办法。', 1, '法律常识'),
(16, '常识判断', '浙江省提出的"最多跑一次"改革属于以下哪个领域的创新？',
 '经济体制改革', '生态文明建设', '社会治理创新', '政务服务改革', 'D',
 '"最多跑一次"是浙江省政府推出的政务服务改革举措，旨在简化行政审批流程。', 1, '浙江常识'),
(17, '常识判断', '公务员面试中"结构化面试"的核心特征是：',
 '考生自由提问', '考官即兴出题', '评估标准预先统一', '不设时限', 'C',
 '结构化面试最核心的特征就是评估标准和题目设计预先统一，确保公平可比。', 1, '面试常识'),
(18, '常识判断', '以下不属于公务员必须履行的义务的是：',
 '遵守宪法法律', '接受监督', '完成本职工作', '公开发表个人政见', 'D',
 '公务员有言论谨慎义务，不能利用职务公开发表政治观点。', 2, '法律常识'),
(19, '常识判断', '浙江省公务员招录中，笔试和面试成绩通常各占总成绩的比例约为：',
 '3:7', '5:5', '6:4', '7:3', 'B',
 '浙江省考一般笔试面试各占50%，即5:5。', 2, '考试常识'),
(20, '常识判断', '关于公务员任职回避，以下说法正确的是：',
 '没有回避制度', '夫妻可在同一机关', '近亲属不得有隶属', '同学也算回避', 'C',
 '公务员法规定夫妻、直系血亲等近亲属不得在同一机关担任有隶属关系的职务。', 2, '回避制度');

-- =====================================================
-- 5. wrong_question
-- =====================================================
CREATE TABLE wrong_question (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    question_id     BIGINT NOT NULL,
    wrong_count     INT NOT NULL DEFAULT 1,
    correct_count   INT NOT NULL DEFAULT 0,
    last_wrong_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    last_correct_time DATETIME,
    note            VARCHAR(500),
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_question (user_id, question_id),
    FOREIGN KEY (user_id) REFERENCES user(id) ON DELETE CASCADE,
    FOREIGN KEY (question_id) REFERENCES question(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO wrong_question (id, user_id, question_id, wrong_count, correct_count, last_wrong_time, note) VALUES
(1, 2, 5, 3, 1, '2026-06-21 20:15:00', '充分条件和必要条件容易混淆。'),
(2, 2, 8, 2, 0, '2026-06-22 14:30:00', '排序推理需要画图辅助。');

-- =====================================================
-- 6. interview_record
-- =====================================================
CREATE TABLE interview_record (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT NOT NULL,
    position_category VARCHAR(50),
    question        TEXT NOT NULL,
    answer          TEXT,
    followup        TEXT,
    followup_answer TEXT,
    score           DECIMAL(5,1),
    dimensions      TEXT,
    report          TEXT,
    duration_sec    INT,
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES user(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO interview_record (id, user_id, position_category, question, answer, score, dimensions, report, create_time) VALUES
(1, 2, '综合管理',
 '基层数字化系统上线后，部分群众不会使用线上服务窗口，你会如何处理？',
 '首先，我会保留线下窗口和帮办服务，避免群众因为不会使用系统而办不成事。其次，梳理高频事项制作简明操作指引，安排工作人员现场引导。再次，收集群众反馈推动系统优化。最后，建立数据跟踪机制，持续提升公共服务效率。',
 82.0,
 '{"审题准确性":85,"逻辑结构":82,"内容充实度":78,"岗位匹配度":80,"表达规范性":83,"应变创新":76}',
 '回答结构完整，层次清晰，体现了公共服务意识。建议在具体措施上更加细化，增加定量化考核指标。',
 '2026-06-20 10:00:00');

-- =====================================================
-- 7. policy_document
-- =====================================================
CREATE TABLE policy_document (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    title          VARCHAR(300) NOT NULL,
    content        LONGTEXT NOT NULL,
    source         VARCHAR(200),
    publish_time   DATETIME,
    category       VARCHAR(50),
    vector_status  VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    chunk_count    INT DEFAULT 0,
    file_url       VARCHAR(255),
    create_time    DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time    DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO policy_document (id, title, content, source, publish_time, category) VALUES
(1, '浙江省2026年度考试录用公务员公告',
 '根据公务员法和公务员录用有关规定，浙江省公务员局决定组织实施2026年度全省各级机关单位考试录用公务员工作。报考人员应当具备以下条件：具有中华人民共和国国籍；年龄在18周岁以上、35周岁以下；拥护中华人民共和国宪法；具有良好的品行；具有正常履行职责的身体条件；具有符合职位要求的工作能力；具有大专以上文化程度；具备公务员主管部门规定的拟任职位所要求的其他资格条件。各招录机关的招录人数、具体职位、资格条件等详见浙江省公务员考试录用网。报名采取网上报名方式进行，报名时间预计为2026年2月。笔试包括行政职业能力测验和申论两科。',
 '浙江省公务员考试录用网', '2026-01-15', '招录公告'),

(2, '浙江省公务员招录报考指南（2026版）',
 '报考人员应具有符合职位要求的学历、专业、年龄、政治面貌及其他资格条件。职位表中专业要求为"不限"的，符合其他条件即可报考。专业要求参照教育部专业目录执行，专业名称需严格一致。学历要求分为：专科、本科、本科及以上、硕士、硕士及以上、博士。职位要求中明确英语等级、基层工作经历、政治面貌等条件的，报考人员须在资格复审前取得相应证明材料。基层工作经历是指在地市级以下党政机关、企事业单位及其他经济组织、社会组织等工作的经历。应届毕业生不受基层工作经历限制。',
 '浙江省公务员考试录用网', '2026-02-01', '报考指南'),

(3, '浙江省公务员考试面试工作实施细则',
 '面试主要测查综合分析能力、计划组织协调能力、应变能力、语言表达能力和岗位匹配性。面试采用结构化面试方式进行，实行考官、考生双抽签制度。每位考生面试时间一般为15至20分钟，面试题量为3至4道题。面试成绩满分为100分，60分为合格线。面试考官由持有面试考官资格证书的人员担任，每个面试考评组由7名考官组成。面试成绩当场公布。考试总成绩按笔试成绩50%、面试成绩50%的比例合成。',
 '浙江省公务员局', '2026-04-20', '面试公告'),

(4, '公务员录用体检和考察工作规定',
 '体检和考察按照公务员录用有关规定执行。体检标准参照《公务员录用体检通用标准（试行）》及操作手册执行。公安、监狱、强制隔离戒毒管理机关的人民警察和法院、检察院的司法警察职位，按照《公务员录用体检特殊标准（试行）》执行。考察工作按照《公务员录用考察办法（试行）》有关规定进行，重点考察政治素质、道德品行、能力素质、学习和工作表现、遵纪守法、廉洁自律等方面。考生应保持通讯畅通，并按要求提交个人档案、学历学位证书等材料。',
 '浙江省公务员局', '2026-05-10', '体检考察'),

(5, '公务员报考诚信承诺及违规处理办法',
 '报考人员应当诚信报考，如实填写个人信息，不得弄虚作假。资格审查贯穿招录全过程，凡发现报考人员不符合报考资格条件的，取消其报考或录用资格。对有违纪违规行为的，将按照《公务员考试录用违纪违规行为处理办法》予以处理。情节严重的，将记入公务员考试录用诚信档案库，记录期限为五年。特别严重的，将长期记录，并依法追究法律责任。报考人员提供虚假报考申请材料的，一经查实即取消报考资格。伪造、变造有关证件、材料的，按照有关规定严肃处理。',
 '浙江省人力资源和社会保障厅', '2026-01-15', '诚信规定'),

(6, '浙江省2026年度考试录用公务员职位表编制说明',
 '2026年度全省各级机关单位计划考试录用公务员约5000名。职位分为综合管理类、行政执法类、专业技术类三大类别。综合管理类岗位主要面向应届毕业生和社会人员；行政执法类岗位主要面向法律、公共管理等专业；专业技术类岗位主要面向计算机、财务、医学等专业。职位条件设置遵循必要性原则，不得设置与岗位职责无关的限制条件。专业要求原则上按照教育部专业目录规范设置，对于确实需要跨专业门类的岗位，可设置"不限"专业要求。学历要求根据岗位实际需要合理设置，原则上不应随意提高学历门槛。',
 '浙江省公务员考试录用网', '2026-02-05', '职位说明');

-- =====================================================
-- 8. rag_chunk
-- =====================================================
CREATE TABLE rag_chunk (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_id     BIGINT NOT NULL,
    chunk_text      TEXT NOT NULL,
    chunk_index     INT NOT NULL,
    vector_id       VARCHAR(100),
    create_time     DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (document_id) REFERENCES policy_document(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SELECT 'init.sql executed successfully!' AS result;
