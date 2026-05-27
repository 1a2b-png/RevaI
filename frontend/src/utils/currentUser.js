// frontend/src/utils/currentUser.js
// 兼容多种登录态存法的"当前用户"解析器。
// 按优先级依次尝试：Pinia/Vuex store -> localStorage 对象 -> 分开的键
//   -> sessionStorage -> 解 JWT token -> 游客兜底。
// 任何一步取到 userId 就返回，全失败才发游客身份。
//
// 用法：
//   import { resolveCurrentUser } from '../utils/currentUser';
//   const me = ref(resolveCurrentUser());

// ---- 把任意形状的用户对象规范成 { userId, username, avatar } ----
function normalize(u) {
  if (!u || typeof u !== 'object') return null;
  const id = u.id ?? u.userId ?? u.uid ?? u.user_id;
  if (id === undefined || id === null || id === '') return null;
  return {
    userId: id,
    username: u.username || u.name || u.nickname || ('User' + id),
    avatar: u.avatar || u.avatarUrl || u.avatar_url || '',
  };
}

// ---- 1) Pinia / Vuex ----
// 这两个都需要拿到 store 实例。最稳妥的方式是登录后把实例挂到
// window.__APP_STORE__（见文件底部注册说明）。这里做无侵入探测：
function fromStore() {
  // Pinia: 常见做法是登录后 window.__pinia__ 或自定义全局
  try {
    // 1a. 如果你按文件底部建议注册了 window.__getCurrentUser__
    if (typeof window !== 'undefined' && typeof window.__getCurrentUser__ === 'function') {
      const u = normalize(window.__getCurrentUser__());
      if (u) return u;
    }
    // 1b. 直接挂的用户对象
    if (typeof window !== 'undefined' && window.__CURRENT_USER__) {
      const u = normalize(window.__CURRENT_USER__);
      if (u) return u;
    }
    // 1c. Vuex：挂在 window.__store__ 上，常见 getter / state 路径
    if (typeof window !== 'undefined' && window.__store__) {
      const s = window.__store__;
      const cand =
        s.getters?.['user/currentUser'] ||
        s.getters?.currentUser ||
        s.state?.user?.info ||
        s.state?.user ||
        s.state?.auth?.user;
      const u = normalize(cand);
      if (u) return u;
    }
  } catch (e) { /* ignore */ }
  return null;
}

// ---- 2) localStorage：整个 user 对象 ----
function fromLocalObject() {
  for (const key of ['auth_user', 'user', 'userInfo', 'currentUser', 'authUser']) {
    try {
      const raw = localStorage.getItem(key);
      if (raw) {
        const u = normalize(JSON.parse(raw));
        if (u) return u;
      }
    } catch (e) { /* ignore */ }
  }
  return null;
}

// ---- 3) localStorage：分开存的键 ----
function fromLocalKeys() {
  const id = localStorage.getItem('userId') || localStorage.getItem('uid');
  if (id) {
    return normalize({
      id,
      username:
        localStorage.getItem('auth_username') ||
        localStorage.getItem('username') ||
        localStorage.getItem('name'),
      avatar: localStorage.getItem('avatar'),
    });
  }
  return null;
}

// ---- 4) sessionStorage（有些项目把登录态放这）----
function fromSession() {
  for (const key of ['user', 'userInfo', 'currentUser']) {
    try {
      const raw = sessionStorage.getItem(key);
      if (raw) {
        const u = normalize(JSON.parse(raw));
        if (u) return u;
      }
    } catch (e) { /* ignore */ }
  }
  return null;
}

// ---- 5) 解 JWT token 的 payload ----
// 不验证签名，只取里面的 id/username 用于显示（够用了）。
function fromToken() {
  let token = null;
  for (const key of ['auth_token', 'token', 'access_token', 'jwt', 'Authorization']) {
    token = localStorage.getItem(key) || sessionStorage.getItem(key);
    if (token) break;
  }
  if (!token) return null;
  token = token.replace(/^Bearer\s+/i, '');
  const parts = token.split('.');
  if (parts.length < 2) return null;
  try {
    const json = JSON.parse(
      decodeURIComponent(
        atob(parts[1].replace(/-/g, '+').replace(/_/g, '/'))
          .split('')
          .map((c) => '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2))
          .join('')
      )
    );
    // 常见 JWT 字段：sub / userId / id / username
    return normalize({
      id: json.userId ?? json.id ?? json.sub,
      username: json.username ?? json.name,
      avatar: json.avatar,
    });
  } catch (e) {
    return null;
  }
}

// ---- 6) 游客兜底（稳定 id，刷新不变）----
function guest() {
  let guestId = localStorage.getItem('guestId');
  if (!guestId) {
    guestId = String(Math.floor(Math.random() * 1e9));
    localStorage.setItem('guestId', guestId);
  }
  return { userId: Number(guestId), username: 'Guest-' + guestId.slice(0, 4), avatar: '' };
}

export function resolveCurrentUser() {
  return (
    fromStore() ||
    fromLocalObject() ||
    fromLocalKeys() ||
    fromSession() ||
    fromToken() ||
    guest()
  );
}

export default resolveCurrentUser;

/* =====================================================================
 *  如果你用 Pinia / Vuex，最干净的接法是在登录成功后注册一个取值函数。
 *  在你的 main.js（创建 app 之后）或登录逻辑里加一行：
 *
 *  // Pinia 例：
 *  import { useUserStore } from '@/stores/user';
 *  window.__getCurrentUser__ = () => useUserStore().user;
 *
 *  // Vuex 例：
 *  window.__store__ = store;   // store 是 createStore(...) 的返回值
 *
 *  注册后，本文件第 1 步就能直接拿到 store 里的真实用户，
 *  无需依赖 localStorage。两种都没注册时，自动回退到 localStorage 等。
 * ===================================================================== */