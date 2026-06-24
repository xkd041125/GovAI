export const userProfile = {
  name: '陈同学',
  major: '计算机科学与技术',
  education: '本科',
  politicalStatus: '共青团员',
  englishLevel: 'CET-4',
  targetCity: '杭州',
  studyDays: 96
};

export const positions = [
  {
    id: 1,
    year: 2026,
    name: '数字政府建设一级科员',
    department: '杭州市数据资源管理局',
    city: '杭州',
    category: '综合管理',
    majorRequirement: ['计算机科学与技术', '软件工程', '网络工程', '数据科学与大数据技术'],
    educationRequirement: '本科及以上',
    politicalRequirement: '不限',
    englishRequirement: '不限',
    recruitNum: 2,
    applyNum: 184,
    entryScore: 139.5,
    description: '参与政务数据治理、数字化项目管理和公共数据平台建设。'
  },
  {
    id: 2,
    year: 2026,
    name: '基层综合执法一级科员',
    department: '宁波市鄞州区综合行政执法队',
    city: '宁波',
    category: '行政执法',
    majorRequirement: ['法学类', '公共管理类', '不限'],
    educationRequirement: '本科及以上',
    politicalRequirement: '不限',
    englishRequirement: '不限',
    recruitNum: 4,
    applyNum: 312,
    entryScore: 134.2,
    description: '负责基层行政执法、群众协调和日常巡查工作。'
  },
  {
    id: 3,
    year: 2026,
    name: '信息安全管理一级科员',
    department: '温州市公安局',
    city: '温州',
    category: '公安技术',
    majorRequirement: ['信息安全', '网络空间安全', '计算机科学与技术'],
    educationRequirement: '本科及以上',
    politicalRequirement: '中共党员',
    englishRequirement: '不限',
    recruitNum: 1,
    applyNum: 76,
    entryScore: 136.8,
    description: '承担网络安全监管、数据安全分析和技术支撑工作。'
  },
  {
    id: 4,
    year: 2026,
    name: '乡镇机关一级科员',
    department: '湖州市安吉县乡镇机关',
    city: '湖州',
    category: '基层治理',
    majorRequirement: ['不限'],
    educationRequirement: '本科及以上',
    politicalRequirement: '不限',
    englishRequirement: '不限',
    recruitNum: 6,
    applyNum: 428,
    entryScore: 132.1,
    description: '从事基层治理、公共服务、乡村振兴和综合文字工作。'
  },
  {
    id: 5,
    year: 2026,
    name: '财政管理一级科员',
    department: '绍兴市财政局',
    city: '绍兴',
    category: '财政税务',
    majorRequirement: ['财政学', '会计学', '财务管理', '审计学'],
    educationRequirement: '本科及以上',
    politicalRequirement: '不限',
    englishRequirement: 'CET-4',
    recruitNum: 2,
    applyNum: 121,
    entryScore: 137.6,
    description: '负责预算管理、绩效评价和财政资金监管。'
  },
  {
    id: 6,
    year: 2026,
    name: '大数据分析一级科员',
    department: '金华市统计局',
    city: '金华',
    category: '统计分析',
    majorRequirement: ['统计学', '应用统计学', '数据科学与大数据技术', '计算机科学与技术'],
    educationRequirement: '本科及以上',
    politicalRequirement: '不限',
    englishRequirement: '不限',
    recruitNum: 3,
    applyNum: 168,
    entryScore: 135.9,
    description: '参与统计调查、数据建模、经济运行分析和可视化报告制作。'
  }
];

export const history = [
  { year: 2022, city: '杭州', positionCount: 268, recruitNum: 391, applyNum: 31600, entryScore: 134.1 },
  { year: 2023, city: '杭州', positionCount: 281, recruitNum: 426, applyNum: 35620, entryScore: 135.3 },
  { year: 2024, city: '杭州', positionCount: 296, recruitNum: 445, applyNum: 38900, entryScore: 136.4 },
  { year: 2025, city: '杭州', positionCount: 318, recruitNum: 481, applyNum: 42180, entryScore: 137.2 },
  { year: 2026, city: '杭州', positionCount: 337, recruitNum: 502, applyNum: 45670, entryScore: 138.0 },
  { year: 2022, city: '宁波', positionCount: 221, recruitNum: 348, applyNum: 24800, entryScore: 132.9 },
  { year: 2023, city: '宁波', positionCount: 235, recruitNum: 362, applyNum: 26740, entryScore: 133.7 },
  { year: 2024, city: '宁波', positionCount: 251, recruitNum: 384, applyNum: 29110, entryScore: 134.5 },
  { year: 2025, city: '宁波', positionCount: 263, recruitNum: 402, applyNum: 31820, entryScore: 135.2 },
  { year: 2026, city: '宁波', positionCount: 276, recruitNum: 421, applyNum: 33750, entryScore: 135.8 },
  { year: 2022, city: '温州', positionCount: 198, recruitNum: 301, applyNum: 20140, entryScore: 131.7 },
  { year: 2023, city: '温州', positionCount: 206, recruitNum: 318, applyNum: 21980, entryScore: 132.5 },
  { year: 2024, city: '温州', positionCount: 219, recruitNum: 336, applyNum: 23680, entryScore: 133.4 },
  { year: 2025, city: '温州', positionCount: 227, recruitNum: 351, applyNum: 25240, entryScore: 134.0 },
  { year: 2026, city: '温州', positionCount: 239, recruitNum: 367, applyNum: 27100, entryScore: 134.8 }
];

export const policies = [
  {
    id: 1,
    title: '浙江省各级机关单位考试录用公务员报考指南',
    publishTime: '2026-02-01',
    source: '浙江省公务员考试录用网',
    content: '报考人员应具有符合职位要求的学历、专业、年龄、政治面貌及其他资格条件。职位表中专业要求为“不限”的，符合其他条件即可报考。'
  },
  {
    id: 2,
    title: '浙江省公务员招录职位资格条件说明',
    publishTime: '2026-02-03',
    source: '浙江组织工作网',
    content: '职位要求中明确英语等级、基层工作经历、政治面貌等条件的，报考人员须在资格复审前取得相应证明材料。'
  },
  {
    id: 3,
    title: '浙江省公务员考试面试工作说明',
    publishTime: '2026-04-20',
    source: '浙江省公务员局',
    content: '面试主要测查综合分析能力、计划组织协调能力、应变能力、语言表达能力和岗位匹配性。'
  },
  {
    id: 4,
    title: '公务员录用体检和考察注意事项',
    publishTime: '2026-05-10',
    source: '浙江省公务员局',
    content: '体检和考察按照公务员录用有关规定执行。考生应保持通讯畅通，并按要求提交个人档案、学历学位等材料。'
  }
];

export const questions = [
  {
    id: 1,
    type: '言语理解',
    title: '数字政府建设不是简单地把线下流程搬到线上，而是要通过数据共享和流程再造提升治理效能。最能概括这段话的是：',
    options: ['数字政府重在技术堆叠', '数字政府应重视流程优化', '线下流程已经不重要', '数据共享会替代公共服务'],
    answer: 'B',
    analysis: '文段强调“不是简单搬到线上”，重点在“数据共享和流程再造”，因此选择 B。'
  },
  {
    id: 2,
    type: '判断推理',
    title: '所有通过资格复审的考生都提交了材料，小李提交了材料。因此可以推出：',
    options: ['小李通过了资格复审', '小李可能通过资格复审', '提交材料的一定通过资格复审', '未提交材料也能通过资格复审'],
    answer: 'B',
    analysis: '由“通过复审 -> 提交材料”不能反推“提交材料 -> 通过复审”，只能说可能。'
  },
  {
    id: 3,
    type: '资料分析',
    title: '某岗位报名人数 180 人，招录 3 人，则报录比为：',
    options: ['30:1', '45:1', '60:1', '90:1'],
    answer: 'C',
    analysis: '报录比 = 报名人数 / 招录人数 = 180 / 3 = 60。'
  }
];

export const wrongQuestions = [
  {
    id: 1,
    questionId: 2,
    wrongCount: 3,
    lastWrongTime: '2026-06-21 20:15',
    note: '充分条件和必要条件容易混淆。'
  }
];
