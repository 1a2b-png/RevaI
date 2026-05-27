<template>
  <div class="study-room">
    <header class="room-header">
      <div class="header-info">
        <button class="back-btn" @click="leaveRoom" title="Back to rooms">←</button>
        <div class="room-title-block">
          <h1 class="room-title">{{ roomName || 'Loading Room...' }}</h1>
          <div class="room-meta">
            <span class="live-indicator"><span class="live-dot"></span>Live</span>
            <span>·</span>
            <span><strong>{{ onlineCount }}</strong> online</span>
          </div>
        </div>
      </div>
      <div class="header-actions">
        <button class="btn btn-danger" @click="leaveRoom">Leave Room</button>
      </div>
    </header>

    <main class="room-body">
      <aside class="me-panel">
        <div class="me-label">My Session</div>
        <div class="me-identity">
          <div class="me-avatar" :style="{ background: me.avatar ? 'transparent' : colorOf(me.username) }">
            <img
              v-if="me.avatar"
              :src="getAvatarUrl(me.avatar)"
              :alt="me.username"
              @error="onAvatarError"
            />
            <span v-else>{{ initials(me.username) }}</span>
          </div>
          <div>
            <div class="me-name">{{ me.username }}</div>
            <div class="me-status">
              <span class="live-dot" style="width:5px;height:5px;"></span>Focusing
            </div>
          </div>
        </div>
        <div class="me-timer-block">
          <div class="me-timer-label">Focused For</div>
          <div class="me-timer">{{ formatTime(myElapsed) }}</div>
        </div>
        <div class="room-stats">
          <div class="room-stat">
            <div class="room-stat-value">{{ onlineCount }}</div>
            <div class="room-stat-label">Online Now</div>
          </div>
          <div class="room-stat">
            <div class="room-stat-value">{{ formatShort(averageElapsed) }}</div>
            <div class="room-stat-label">Average</div>
          </div>
        </div>
      </aside>

      <section class="study-hall">
        <div class="hall-title-row">
          <div class="hall-title">Study Hall</div>
          <div class="hall-subtitle">{{ roomDescription || '...' }}</div>
        </div>

        <div class="desks-grid">
          <div
            v-for="m in sortedMembers"
            :key="m.userId"
            class="desk"
            :class="{ 'is-me': m.isMe }"
          >
            <div class="desk-avatar-wrap">
              <div
                class="desk-avatar"
                :style="{ background: m.avatar ? 'transparent' : (m.isMe ? '#007bff' : colorOf(m.username)) }"
              >
                <img
                  v-if="m.avatar"
                  :src="getAvatarUrl(m.avatar)"
                  :alt="m.username"
                  @error="onAvatarError"
                />
                <span v-else>{{ initials(m.username) }}</span>
              </div>
              <div class="status-light"></div>
            </div>
            <div class="desk-name">{{ m.username }}</div>
            <div class="desk-timer">
              <div class="desk-timer-value">{{ formatTime(elapsedOf(m)) }}</div>
              <div class="desk-timer-label">Focused</div>
            </div>
          </div>

          <div v-for="n in emptySeats" :key="'empty-' + n" class="desk empty">
            <div class="empty-icon">🪑</div>
            <div class="empty-text">Empty seat</div>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import studyRoomSocket, { EVENTS } from '../utils/studyRoomSocket';
import { resolveCurrentUser } from '../utils/currentUser';

const route = useRoute();
const router = useRouter();

const roomId = route.params.id;

const me = ref(resolveCurrentUser());

const roomName = ref('');
const roomDescription = ref('');
const capacity = ref(12);

const members = ref([]);

const nowTick = ref(Date.now());
let tickTimer = null;

function elapsedOf(member) {
  const _ = nowTick.value;
  return Math.max(0, Math.floor((Date.now() - member.joinTime) / 1000));
}

const myElapsed = computed(() => {
  const meMember = members.value.find((m) => m.isMe);
  return meMember ? elapsedOf(meMember) : 0;
});

const onlineCount = computed(() => members.value.length);

const sortedMembers = computed(() =>
  [...members.value].sort((a, b) => elapsedOf(b) - elapsedOf(a))
);

const emptySeats = computed(() => {
  const free = Math.max(0, capacity.value - members.value.length);
  // Only show enough empty desks to round out the current row (avoid a wall
  // of empty chairs when a large-capacity room has only a few people).
  const minSlots = 6;
  const target = Math.max(minSlots, members.value.length);
  const toShow = Math.max(0, target - members.value.length);
  return Math.min(free, toShow);
});

const averageElapsed = computed(() => {
  if (members.value.length === 0) return 0;
  const total = members.value.reduce((sum, m) => sum + elapsedOf(m), 0);
  return Math.floor(total / members.value.length);
});

function formatTime(totalSec) {
  const h = String(Math.floor(totalSec / 3600)).padStart(2, '0');
  const m = String(Math.floor((totalSec % 3600) / 60)).padStart(2, '0');
  const s = String(totalSec % 60).padStart(2, '0');
  return `${h}:${m}:${s}`;
}
function formatShort(totalSec) {
  const h = Math.floor(totalSec / 3600);
  const m = Math.floor((totalSec % 3600) / 60);
  return h > 0 ? `${h}h ${m}m` : `${m}m`;
}
function initials(name) {
  if (!name) return '?';
  return name.split(' ').map((n) => n[0]).join('').slice(0, 2).toUpperCase();
}
const PALETTE = ['#007bff', '#27ae60', '#f2994a', '#d93838', '#9b51e0'];
function colorOf(name) {
  let hash = 0;
  for (let i = 0; i < (name || '').length; i++) {
    hash = name.charCodeAt(i) + ((hash << 5) - hash);
  }
  return PALETTE[Math.abs(hash) % PALETTE.length];
}

// Profile URL
function getAvatarUrl(avatar) {
  if (!avatar) return '';
  if (avatar.startsWith('http://') || avatar.startsWith('https://')) return avatar;
  if (avatar.startsWith('/')) return `http://localhost:8080${avatar}`;
  return avatar;
}

function onAvatarError(event) {
  event.target.style.display = 'none';
}

function onRoomMembers(data) {
  if (String(data.roomId) !== String(roomId)) return;
  roomName.value = data.roomName || '';
  roomDescription.value = data.roomDescription || '';
  if (data.capacity) capacity.value = data.capacity;
  members.value = (data.members || []).map((m) => ({
    ...m,
    isMe: String(m.userId) === String(me.value.userId),
  }));
}

function onMemberJoined(data) {
  if (String(data.roomId) !== String(roomId)) return;
  if (!members.value.find((m) => m.userId === data.member.userId)) {
    members.value.push({
      ...data.member,
      isMe: String(data.member.userId) === String(me.value.userId),
    });
  }
}
function onMemberLeft(data) {
  if (String(data.roomId) !== String(roomId)) return;
  members.value = members.value.filter((m) => m.userId !== data.userId);
}

// Server rejects the join (room full or group-only & not a member).
function onJoinRejected(data) {
  if (data && data.roomId && String(data.roomId) !== String(roomId)) return;
  hasLeft = true; // nothing to leave; we never actually joined
  alert((data && data.reason) || 'This room is full or no longer available.');
  router.replace({ name: 'study-rooms' });
}

// Owner deleted the room while we were inside.
function onRoomDeleted(data) {
  if (data && data.roomId && String(data.roomId) !== String(roomId)) return;
  hasLeft = true;
  alert('This room has been closed by its owner.');
  router.replace({ name: 'study-rooms' });
}

let hasLeft = false;
function leaveRoom() {
  if (!confirm('Leave this room? Your focus time will be saved.')) return;
  doLeave();
  router.push({ name: 'study-rooms' });
}
function doLeave() {
  if (hasLeft) return;
  hasLeft = true;
  studyRoomSocket.leaveRoom();
}

function onBeforeUnload() {
  doLeave();
}

onMounted(() => {
  studyRoomSocket.on(EVENTS.ROOM_MEMBERS, onRoomMembers);
  studyRoomSocket.on(EVENTS.MEMBER_JOINED, onMemberJoined);
  studyRoomSocket.on(EVENTS.MEMBER_LEFT, onMemberLeft);
  studyRoomSocket.on(EVENTS.JOIN_REJECTED, onJoinRejected);
  studyRoomSocket.on(EVENTS.ROOM_DELETED, onRoomDeleted);

  studyRoomSocket.joinRoom(roomId, me.value);

  tickTimer = setInterval(() => {
    nowTick.value = Date.now();
  }, 1000);

  window.addEventListener('beforeunload', onBeforeUnload);
});

onBeforeUnmount(() => {
  clearInterval(tickTimer);
  doLeave();
  studyRoomSocket.off(EVENTS.ROOM_MEMBERS, onRoomMembers);
  studyRoomSocket.off(EVENTS.MEMBER_JOINED, onMemberJoined);
  studyRoomSocket.off(EVENTS.MEMBER_LEFT, onMemberLeft);
  studyRoomSocket.off(EVENTS.JOIN_REJECTED, onJoinRejected);
  studyRoomSocket.off(EVENTS.ROOM_DELETED, onRoomDeleted);
  window.removeEventListener('beforeunload', onBeforeUnload);
});
</script>

<style scoped>
* {
  box-sizing: border-box;
}
.study-room {
  height: 100vh;
  overflow: hidden;
  display: flex;
  flex-direction: column;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
  color: #334e68;
}

.room-header {
  background: #ffffff;
  border-bottom: 1px solid #e2eaf2;
  padding: 14px 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-shrink: 0;
  z-index: 100;
  box-shadow: 0 1px 3px rgba(16, 42, 67, 0.02);
}
.header-info {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}
.back-btn {
  background: #f0f4f8;
  border: none;
  width: 34px;
  height: 34px;
  border-radius: 8px;
  cursor: pointer;
  color: #486581;
  font-size: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.15s;
  flex-shrink: 0;
}
.back-btn:hover {
  background: #e2eaf2;
  color: #102a43;
}
.room-title-block {
  min-width: 0;
}
.room-title {
  margin: 0;
  font-size: 17px;
  font-weight: 700;
  color: #102a43;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
.room-meta {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 2px;
  font-size: 12px;
  color: #627d98;
  font-weight: 500;
}
.room-meta strong {
  color: #102a43;
}
.live-indicator {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  color: #1f8b24;
  font-weight: 600;
}
.live-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #27ae60;
  box-shadow: 0 0 0 3px rgba(39, 174, 96, 0.15);
  animation: pulse 2s ease-in-out infinite;
}
@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 3px rgba(39, 174, 96, 0.15); }
  50% { box-shadow: 0 0 0 5px rgba(39, 174, 96, 0.05); }
}

.btn {
  padding: 8px 16px;
  border-radius: 6px;
  font-size: 13px;
  font-weight: 500;
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.15s ease-in-out;
}
.btn-danger {
  color: #d93838;
  border-color: #f5c2c2;
  background: #fff;
}
.btn-danger:hover {
  background: #d93838;
  color: #fff;
  border-color: #d93838;
}

.room-body {
  flex: 1;
  min-height: 0;
  width: 100%;
  max-width: 1320px;
  margin: 0 auto;
  padding: 20px 24px;
  display: grid;
  grid-template-columns: 260px 1fr;
  gap: 24px;
  align-items: stretch;
  overflow: hidden;
}

.me-panel {
  background: #ffffff;
  border: 1px solid #e2eaf2;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(16, 42, 67, 0.03);
  padding: 22px 20px;
  align-self: start;
}
.me-label {
  font-size: 11px;
  color: #94a3b8;
  font-weight: 700;
  letter-spacing: 0.8px;
  text-transform: uppercase;
  margin-bottom: 14px;
}
.me-identity {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}
.me-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: #007bff;
  color: #fff;
  font-size: 18px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 2px 6px rgba(0, 123, 255, 0.25);
  overflow: hidden;
  flex-shrink: 0;
}
.me-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.me-name {
  font-size: 15px;
  font-weight: 700;
  color: #102a43;
}
.me-status {
  font-size: 12px;
  color: #1f8b24;
  font-weight: 600;
  margin-top: 2px;
  display: flex;
  align-items: center;
  gap: 4px;
}
.me-timer-block {
  text-align: center;
  padding: 18px 0;
  border-top: 1px solid #f0f4f8;
  border-bottom: 1px solid #f0f4f8;
  margin-bottom: 18px;
}
.me-timer-label {
  font-size: 11px;
  color: #627d98;
  font-weight: 600;
  text-transform: uppercase;
  margin-bottom: 8px;
}
.me-timer {
  font-size: 32px;
  font-weight: 700;
  color: #007bff;
  font-variant-numeric: tabular-nums;
  letter-spacing: -1px;
  line-height: 1;
}
.room-stats {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
}
.room-stat {
  text-align: center;
}
.room-stat-value {
  font-size: 20px;
  font-weight: 700;
  color: #102a43;
  font-variant-numeric: tabular-nums;
  line-height: 1;
}
.room-stat-label {
  font-size: 10px;
  color: #627d98;
  font-weight: 600;
  text-transform: uppercase;
  margin-top: 5px;
}

.study-hall {
  background: linear-gradient(180deg, #ffffff 0%, #fafbfd 100%);
  border: 1px solid #e2eaf2;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(16, 42, 67, 0.03);
  padding: 20px 24px;
  display: flex;
  flex-direction: column;
  min-height: 0;
  overflow: hidden;
}
.hall-title-row {
  flex-shrink: 0;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid #f0f4f8;
}
.hall-title {
  font-size: 15px;
  font-weight: 700;
  color: #102a43;
}
.hall-subtitle {
  font-size: 12px;
  color: #627d98;
  margin-top: 2px;
}

.desks-grid {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(120px, 1fr));
  grid-auto-rows: 132px;
  gap: 12px;
  align-content: start;
}
.desk {
  background: #ffffff;
  border: 1px solid #e2eaf2;
  border-radius: 10px;
  padding: 12px 10px;
  text-align: center;
  transition: all 0.2s;
  position: relative;
  min-height: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 6px;
}
.desk:hover {
  border-color: #c8d6e5;
  transform: translateY(-1px);
}
.desk.is-me {
  background: linear-gradient(180deg, #f5f9ff 0%, #ffffff 70%);
  border-color: #b8d4ff;
  box-shadow: 0 0 0 3px rgba(0, 123, 255, 0.08);
}
.desk.is-me::after {
  content: 'YOU';
  position: absolute;
  top: 8px;
  right: 8px;
  font-size: 9px;
  font-weight: 700;
  color: #007bff;
  background: #e3f0ff;
  padding: 2px 6px;
  border-radius: 4px;
  letter-spacing: 0.5px;
}
.desk-avatar-wrap {
  position: relative;
}
.desk-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}
.desk-avatar img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}
.status-light {
  position: absolute;
  bottom: 0;
  right: 0;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #27ae60;
  border: 2px solid #ffffff;
  box-shadow: 0 0 6px rgba(39, 174, 96, 0.5);
}
.desk.is-me .status-light {
  background: #007bff;
  box-shadow: 0 0 6px rgba(0, 123, 255, 0.5);
}
.desk-name {
  font-size: 12.5px;
  font-weight: 600;
  color: #102a43;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.desk-timer {
  background: #f4f7fa;
  border-radius: 6px;
  padding: 5px 10px;
  width: 100%;
}
.desk-timer-value {
  font-size: 15px;
  font-weight: 700;
  color: #102a43;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.3px;
  line-height: 1;
}
.desk-timer-label {
  font-size: 9.5px;
  color: #627d98;
  font-weight: 600;
  text-transform: uppercase;
  margin-top: 3px;
}
.desk.is-me .desk-timer {
  background: #e3f0ff;
}
.desk.is-me .desk-timer-value {
  color: #0069d9;
}

.desk.empty {
  background: #fafbfd;
  border-style: dashed;
  border-color: #e2eaf2;
  color: #cbd5e1;
  justify-content: center;
}
.desk.empty .empty-icon {
  font-size: 24px;
  opacity: 0.7;
}
.desk.empty .empty-text {
  font-size: 11px;
  color: #94a3b8;
  font-weight: 500;
}

@media (max-width: 900px) {
  .study-room {
    height: auto;
    min-height: 100vh;
    overflow: visible;
  }
  .room-body {
    grid-template-columns: 1fr;
    padding: 16px;
    overflow: visible;
  }
  .study-hall {
    overflow: visible;
  }
  .desks-grid {
    overflow: visible;
    grid-auto-rows: auto;
  }
  .desk {
    min-height: 120px;
  }
}
@media (max-width: 500px) {
  .desks-grid {
    grid-template-columns: repeat(auto-fill, minmax(110px, 1fr));
    gap: 10px;
  }
  .room-header {
    padding: 12px 16px;
  }
  .room-title {
    font-size: 15px;
  }
}
</style>