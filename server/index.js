// server/index.js
// 关键改动：原来你大概率是 `app.listen(3001)`。
// 现在改成：用 http.createServer(app) 包一层，把 socket 挂上去，再让 http server 监听。
// 你原有的 AI 代理路由（/api/ai/... 之类）全部保留，原样放进 app 即可。

import express from 'express';
import http from 'http';
import cors from 'cors';
import dotenv from 'dotenv';
import { initStudyRoomSocket } from './socketServer.js';

dotenv.config();

const app = express();

// ===== 你原有的中间件 / 路由（保留）=====
app.use(cors({ origin: ['http://localhost:3000', 'http://127.0.0.1:3000'], credentials: true }));
app.use(express.json({ limit: '5mb' }));

// --- 例：你原来的 AI 代理路由放这里，原样不动 ---
// app.post('/api/ai/chat', async (req, res) => { ... });
// app.post('/api/ai/generate-note', async (req, res) => { ... });

app.get('/health', (req, res) => res.json({ ok: true }));

// ===== 关键：升级成 http server + 挂载 socket =====
const PORT = process.env.PORT || 3001;
const httpServer = http.createServer(app);

initStudyRoomSocket(httpServer, {
  corsOrigin: ['http://localhost:3000', 'http://127.0.0.1:3000'],
});

httpServer.listen(PORT, () => {
  console.log(`Server (HTTP + Socket.IO) running on http://localhost:${PORT}`);
});

/* =========================================================================
 *  如果你的 server/index.js 用的是 CommonJS（require 而不是 import）：
 *
 *  const express = require('express');
 *  const http = require('http');
 *  const { Server } = require('socket.io');
 *  ...
 *  并且把 socketServer.js 里的 import/export 换成 module.exports / require。
 *  （ESM 还是 CJS 取决于你 package.json 里有没有 "type": "module"。）
 * ========================================================================= */
