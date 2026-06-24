import express from 'express';
import cors from 'cors';
import morgan from 'morgan';
import { positionsRouter } from './routes/positions.js';
import { aiRouter } from './routes/ai.js';
import { practiceRouter } from './routes/practice.js';
import { adminRouter } from './routes/admin.js';
import { dashboardRouter } from './routes/dashboard.js';

const app = express();
const port = process.env.PORT || 3001;

app.use(cors());
app.use(express.json({ limit: '2mb' }));
app.use(morgan('dev'));

app.get('/api/health', (req, res) => {
  res.json({
    status: 'ok',
    name: 'GovAI API',
    time: new Date().toISOString()
  });
});

app.use('/api/dashboard', dashboardRouter);
app.use('/api/positions', positionsRouter);
app.use('/api/ai', aiRouter);
app.use('/api/practice', practiceRouter);
app.use('/api/admin', adminRouter);

app.use((req, res) => {
  res.status(404).json({ message: '接口不存在' });
});

app.use((err, req, res, next) => {
  console.error(err);
  res.status(500).json({ message: '服务器内部错误', detail: err.message });
});

app.listen(port, () => {
  console.log(`GovAI backend is running at http://localhost:${port}`);
});
