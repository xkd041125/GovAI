<script setup>
import { computed, onMounted, reactive, ref } from 'vue';
import { api } from './services/api';

const tabs = [
  { key: 'dashboard', label: '备考工作台' },
  { key: 'recommend', label: '岗位推荐' },
  { key: 'analysis', label: '数据分析' },
  { key: 'chat', label: '政策问答' },
  { key: 'interview', label: 'AI 面试' },
  { key: 'practice', label: '刷题错题' },
  { key: 'admin', label: '管理后台' }
];

const activeTab = ref('dashboard');
const loading = ref(true);
const error = ref('');
const overview = ref(null);
const positions = ref([]);
const recommendation = ref([]);
const analysis = ref({ byYear: [], byCity: [] });
const prediction = ref(null);
const chatQuestion = ref('计算机专业可以报哪些岗位？');
const chatResult = ref(null);
const interview = reactive({
  positionName: '数字政府建设一级科员',
  question: '',
  answer: '首先，我会保留线下窗口和帮办服务，避免群众因为不会使用系统而办不成事。其次，梳理高频事项制作简明指引，安排工作人员现场引导。再次，收集群众反馈，推动系统流程优化。最后，建立数据跟踪机制，持续提升公共服务效率。',
  result: null
});
const questions = ref([]);
const currentQuestionIndex = ref(0);
const selectedAnswer = ref('');
const answerResult = ref(null);
const wrongQuestions = ref([]);
const admin = ref(null);

const profile = reactive({
  major: '计算机科学与技术',
  education: '本科',
  politicalStatus: '共青团员',
  englishLevel: 'CET-4',
  targetCity: '杭州'
});

const currentQuestion = computed(() => questions.value[currentQuestionIndex.value]);
const bestPositions = computed(() => recommendation.value.filter((item) => item.eligible).slice(0, 3));

async function loadInitialData() {
  loading.value = true;
  error.value = '';
  try {
    const [overviewData, positionData, analysisData, questionData, wrongData, adminData] = await Promise.all([
      api.overview(),
      api.positions(),
      api.analysis(),
      api.questions(),
      api.wrongQuestions(),
      api.adminSummary()
    ]);
    overview.value = overviewData;
    positions.value = positionData;
    analysis.value = analysisData;
    questions.value = questionData;
    wrongQuestions.value = wrongData;
    admin.value = adminData;
    await runRecommend();
  } catch (err) {
    error.value = err.message;
  } finally {
    loading.value = false;
  }
}

async function runRecommend() {
  const result = await api.recommend(profile);
  recommendation.value = result.list;
  if (result.list[0]) {
    prediction.value = await api.prediction(result.list[0].id);
  }
}

async function askPolicy() {
  chatResult.value = await api.chat(chatQuestion.value);
}

async function createInterviewQuestion() {
  const result = await api.interviewQuestion(interview.positionName);
  interview.question = result.question;
  interview.result = null;
}

async function evaluateInterview() {
  interview.result = await api.evaluateInterview({
    positionName: interview.positionName,
    question: interview.question,
    answer: interview.answer
  });
}

async function submitAnswer(answer) {
  selectedAnswer.value = answer;
  answerResult.value = await api.submitAnswer(currentQuestion.value.id, answer);
}

function nextQuestion() {
  currentQuestionIndex.value = (currentQuestionIndex.value + 1) % questions.value.length;
  selectedAnswer.value = '';
  answerResult.value = null;
}

onMounted(async () => {
  await loadInitialData();
  await askPolicy();
  await createInterviewQuestion();
});
</script>

<template>
  <main class="app-shell">
    <aside class="sidebar">
      <div class="brand">
        <span class="brand-mark">G</span>
        <div>
          <strong>GovAI</strong>
          <small>浙江省考智能备考</small>
        </div>
      </div>

      <nav class="nav-list" aria-label="主导航">
        <button
          v-for="tab in tabs"
          :key="tab.key"
          :class="{ active: activeTab === tab.key }"
          type="button"
          @click="activeTab = tab.key"
        >
          {{ tab.label }}
        </button>
      </nav>
    </aside>

    <section class="content">
      <header class="topbar">
        <div>
          <p class="eyebrow">Graduation Project Demo</p>
          <h1>浙江省公务员智能备考与岗位推荐系统</h1>
        </div>
        <div class="profile-chip" v-if="overview">
          {{ overview.profile.name }} · {{ overview.profile.major }}
        </div>
      </header>

      <div v-if="loading" class="state-card">系统数据加载中...</div>
      <div v-else-if="error" class="state-card danger">{{ error }}</div>

      <template v-else>
        <section v-if="activeTab === 'dashboard'" class="view">
          <div class="metric-grid">
            <article v-for="stat in overview.stats" :key="stat.label" class="metric-card">
              <span>{{ stat.label }}</span>
              <strong>{{ stat.value }}<small>{{ stat.unit }}</small></strong>
            </article>
          </div>

          <div class="two-column">
            <article class="panel">
              <div class="panel-header">
                <h2>今日备考任务</h2>
              </div>
              <ul class="task-list">
                <li v-for="task in overview.tasks" :key="task">{{ task }}</li>
              </ul>
            </article>

            <article class="panel">
              <div class="panel-header">
                <h2>高匹配岗位</h2>
              </div>
              <div class="compact-list">
                <div v-for="item in bestPositions" :key="item.id" class="compact-row">
                  <span>{{ item.name }}</span>
                  <strong>{{ item.score }} 分</strong>
                </div>
              </div>
            </article>
          </div>
        </section>

        <section v-if="activeTab === 'recommend'" class="view">
          <article class="panel">
            <div class="panel-header">
              <h2>个人报考画像</h2>
              <button type="button" @click="runRecommend">重新推荐</button>
            </div>
            <div class="form-grid">
              <label>专业<input v-model="profile.major" /></label>
              <label>学历<input v-model="profile.education" /></label>
              <label>政治面貌<input v-model="profile.politicalStatus" /></label>
              <label>英语等级<input v-model="profile.englishLevel" /></label>
              <label>意向地区<input v-model="profile.targetCity" /></label>
            </div>
          </article>

          <div class="position-grid">
            <article v-for="item in recommendation" :key="item.id" class="position-card">
              <div class="position-title">
                <div>
                  <h3>{{ item.name }}</h3>
                  <p>{{ item.department }} · {{ item.city }}</p>
                </div>
                <strong :class="item.eligible ? 'score good' : 'score muted'">{{ item.score }}</strong>
              </div>
              <p>{{ item.description }}</p>
              <div class="tag-row">
                <span>{{ item.educationRequirement }}</span>
                <span>招 {{ item.recruitNum }} 人</span>
                <span>报录比 {{ item.ratio }}:1</span>
                <span>风险 {{ item.risk }}</span>
              </div>
              <ul class="reason-list">
                <li v-for="reason in item.reasons" :key="reason">{{ reason }}</li>
              </ul>
            </article>
          </div>
        </section>

        <section v-if="activeTab === 'analysis'" class="view">
          <div class="two-column">
            <article class="panel">
              <div class="panel-header">
                <h2>年度招录趋势</h2>
              </div>
              <div class="bar-chart">
                <div v-for="row in analysis.byYear" :key="row.year" class="bar-row">
                  <span>{{ row.year }}</span>
                  <div><i :style="{ width: `${Math.min(100, row.recruitNum / 13)}%` }"></i></div>
                  <strong>{{ row.recruitNum }} 人</strong>
                </div>
              </div>
            </article>

            <article class="panel">
              <div class="panel-header">
                <h2>竞争预测</h2>
              </div>
              <template v-if="prediction">
                <p class="prediction-main">{{ prediction.positionName }}</p>
                <strong class="prediction-score">{{ prediction.predictedRatio }}:1</strong>
                <p>{{ prediction.level }} · {{ prediction.advice }}</p>
              </template>
            </article>
          </div>

          <article class="panel">
            <div class="panel-header">
              <h2>城市热度对比</h2>
            </div>
            <div class="city-grid">
              <div v-for="city in analysis.byCity" :key="city.city" class="city-card">
                <strong>{{ city.city }}</strong>
                <span>岗位 {{ city.positionCount }} 个</span>
                <span>报录比 {{ city.ratio }}:1</span>
                <span>进面均分 {{ city.entryScore }}</span>
              </div>
            </div>
          </article>
        </section>

        <section v-if="activeTab === 'chat'" class="view">
          <article class="panel chat-panel">
            <div class="panel-header">
              <h2>RAG 政策知识库问答</h2>
              <button type="button" @click="askPolicy">提问</button>
            </div>
            <textarea v-model="chatQuestion" rows="3"></textarea>
            <div v-if="chatResult" class="answer-box">
              <strong>智能回答</strong>
              <p>{{ chatResult.answer }}</p>
              <div class="source-list">
                <div v-for="source in chatResult.sources" :key="source.title">
                  <b>{{ source.title }}</b>
                  <span>{{ source.source }} · {{ source.publishTime }}</span>
                  <p>{{ source.excerpt }}</p>
                </div>
              </div>
            </div>
          </article>
        </section>

        <section v-if="activeTab === 'interview'" class="view">
          <article class="panel">
            <div class="panel-header">
              <h2>AI 结构化面试</h2>
              <button type="button" @click="createInterviewQuestion">换一道题</button>
            </div>
            <label class="single-field">目标岗位<input v-model="interview.positionName" /></label>
            <div class="question-box">{{ interview.question }}</div>
            <textarea v-model="interview.answer" rows="7"></textarea>
            <button type="button" @click="evaluateInterview">生成评分报告</button>
          </article>

          <article v-if="interview.result" class="panel">
            <div class="panel-header">
              <h2>面试报告</h2>
              <strong class="score good">{{ interview.result.score }}</strong>
            </div>
            <div class="dimension-grid">
              <div v-for="(value, key) in interview.result.dimensions" :key="key">
                <span>{{ key }}</span>
                <b>{{ value }}</b>
              </div>
            </div>
            <p>{{ interview.result.report }}</p>
            <p class="follow-up">追问：{{ interview.result.followUp }}</p>
          </article>
        </section>

        <section v-if="activeTab === 'practice'" class="view">
          <div class="two-column">
            <article class="panel" v-if="currentQuestion">
              <div class="panel-header">
                <h2>{{ currentQuestion.type }}</h2>
                <button type="button" @click="nextQuestion">下一题</button>
              </div>
              <p class="question-title">{{ currentQuestion.title }}</p>
              <div class="option-grid">
                <button
                  v-for="(option, index) in currentQuestion.options"
                  :key="option"
                  type="button"
                  :class="{ selected: selectedAnswer === String.fromCharCode(65 + index) }"
                  @click="submitAnswer(String.fromCharCode(65 + index))"
                >
                  {{ String.fromCharCode(65 + index) }}. {{ option }}
                </button>
              </div>
              <div v-if="answerResult" class="answer-box">
                <strong>{{ answerResult.message }}</strong>
                <p>正确答案：{{ answerResult.answer }}</p>
                <p>{{ answerResult.analysis }}</p>
              </div>
            </article>

            <article class="panel">
              <div class="panel-header">
                <h2>错题本</h2>
              </div>
              <div class="compact-list">
                <div v-for="wrong in wrongQuestions" :key="wrong.id" class="compact-row tall">
                  <span>{{ wrong.question.title }}</span>
                  <strong>{{ wrong.wrongCount }} 次</strong>
                </div>
              </div>
            </article>
          </div>
        </section>

        <section v-if="activeTab === 'admin'" class="view">
          <article class="panel">
            <div class="panel-header">
              <h2>后台数据概览</h2>
            </div>
            <div class="metric-grid">
              <article class="metric-card">
                <span>岗位数据</span>
                <strong>{{ admin.positionCount }}<small>条</small></strong>
              </article>
              <article class="metric-card">
                <span>政策文档</span>
                <strong>{{ admin.policyCount }}<small>份</small></strong>
              </article>
              <article class="metric-card">
                <span>题库数据</span>
                <strong>{{ admin.questionCount }}<small>道</small></strong>
              </article>
              <article class="metric-card">
                <span>向量化文档</span>
                <strong>{{ admin.vectorizedCount }}<small>份</small></strong>
              </article>
            </div>
            <p class="admin-note">最近导入时间：{{ admin.lastImportTime }}</p>
          </article>
        </section>
      </template>
    </section>
  </main>
</template>
