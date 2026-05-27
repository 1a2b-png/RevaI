<template>
  <div class="study-room-list">
    <header class="page-header">
      <div class="header-left">
        <h1>Study Rooms</h1>
        <div class="subtitle">Join a room and focus together</div>
      </div>
      <div class="header-right">
        <div class="search-box">
          <input
            type="text"
            placeholder="Search rooms..."
            v-model="searchQuery"
          />
        </div>
        <button class="btn btn-primary" @click="openCreateModal">New Room</button>
      </div>
    </header>

    <div class="overview-bar">
      <span>
        <span class="dot"></span>
        <strong>{{ totalOnline }}</strong> people focusing right now
      </span>
      <span><strong>{{ activeRoomCount }}</strong> active rooms</span>
    </div>

    <main class="rooms-grid">
      <div class="room-card create-card" @click="openCreateModal">
        <div class="create-icon">+</div>
        <div class="create-label">Create a Room</div>
        <div class="create-hint">Start a new study session</div>
      </div>

      <div
        v-for="room in filteredRooms"
        :key="room.id"
        class="room-card"
        @click="enterRoom(room.id)"
      >
        <button
          v-if="isOwner(room)"
          class="delete-room-btn"
          title="Delete room"
          @click.stop="confirmDeleteRoom(room)"
        >×</button>
        <div class="room-header">
          <div class="room-name">{{ room.name }}</div>
          <div class="room-badge" :class="{ live: room.onlineCount > 0 }">
            {{ room.onlineCount > 0 ? 'LIVE' : 'EMPTY' }}
          </div>
        </div>
        <div class="room-desc">{{ room.description }}</div>
        <div v-if="room.groupName" class="room-tag group-tag">
          🔒 {{ room.groupName }}
        </div>
        <div class="room-footer">
          <div class="avatar-stack">
            <div
              v-for="m in room.members.slice(0, 3)"
              :key="m.userId"
              class="avatar"
              :style="{ background: colorOf(m.username) }"
            >
              {{ initials(m.username) }}
            </div>
            <div v-if="room.members.length > 3" class="avatar more">
              +{{ room.members.length - 3 }}
            </div>
            <div v-if="room.members.length === 0" class="avatar more empty-avatar">·</div>
          </div>
          <div class="member-count">
            <span class="count-num">{{ room.onlineCount }}</span> / {{ room.capacity || '∞' }}
            <span v-if="room.onlineCount >= (room.capacity || Infinity)" class="full-tag">FULL</span>
          </div>
        </div>
      </div>
    </main>

    <div v-if="showCreateModal" class="modal-mask" @click.self="closeCreateModal">
      <div class="modal-container">
        <h3 class="modal-title">Create a New Study Room</h3>
        <div class="form-group">
          <label>Room Name</label>
          <input
            ref="nameInput"
            type="text"
            v-model="newRoom.name"
            placeholder="e.g. Thesis Writing Group"
            maxlength="40"
          />
        </div>
        <div class="form-group">
          <label>Description</label>
          <textarea
            v-model="newRoom.description"
            rows="2"
            placeholder="What's this room for?"
            maxlength="120"
          ></textarea>
        </div>
        <div class="form-group">
          <label>Capacity</label>
          <input
            type="number"
            v-model.number="newRoom.capacity"
            min="2"
            max="50"
            @input="clampCapacity"
            @blur="clampCapacity"
          />
          <div class="field-hint" :class="{ 'is-error': capacityError }">
            {{ capacityError || 'Between 2 and 50 people.' }}
          </div>
        </div>
        <div class="form-group">
          <label>Visibility</label>
          <select v-model="newRoom.groupId" class="select-input">
            <option :value="null">Public &middot; anyone can join</option>
            <option
              v-for="g in myGroups"
              :key="g.id"
              :value="g.id"
            >
              Group only &middot; {{ g.name }}
            </option>
          </select>
          <div class="field-hint">
            {{ newRoom.groupId
              ? 'Only members of this group can see and enter the room.'
              : 'Visible to everyone on Study Rooms.' }}
          </div>
        </div>
        <div class="modal-footer">
          <button class="btn btn-ghost" @click="closeCreateModal">Cancel</button>
          <button class="btn btn-primary" @click="submitCreate">Create Room</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, nextTick } from 'vue';
import { useRouter } from 'vue-router';
import studyRoomSocket, { EVENTS } from '../utils/studyRoomSocket';
import { api } from '../utils/api';

const router = useRouter();

// --- current user ---
function getCurrentUser() {
  try {
    const raw = localStorage.getItem('auth_user');
    return raw ? JSON.parse(raw) : null;
  } catch (e) {
    return null;
  }
}
const currentUser = getCurrentUser();
const currentUserId = currentUser?.id ?? null;

const myGroups = ref([]);
const myGroupIds = computed(() => new Set(myGroups.value.map((g) => String(g.id))));

const rooms = ref([]);
const searchQuery = ref('');
const showCreateModal = ref(false);
const nameInput = ref(null);
const newRoom = ref({ name: '', description: '', capacity: 20, groupId: null });
const capacityError = ref('');

const CAPACITY_MIN = 2;
const CAPACITY_MAX = 50;

function clampCapacity() {
  let v = Number(newRoom.value.capacity);
  if (Number.isNaN(v)) {
    capacityError.value = 'Please enter a number.';
    return;
  }
  if (v > CAPACITY_MAX) {
    v = CAPACITY_MAX;
    capacityError.value = `Maximum is ${CAPACITY_MAX} people.`;
  } else if (v < CAPACITY_MIN) {
    v = CAPACITY_MIN;
    capacityError.value = `Minimum is ${CAPACITY_MIN} people.`;
  } else {
    capacityError.value = '';
  }
  newRoom.value.capacity = v;
}

const roomsWithCount = computed(() =>
  rooms.value.map((r) => ({ ...r, onlineCount: r.members.length }))
);

// A group-only room is visible only to its members.
function canSeeRoom(r) {
  if (!r.groupId) return true; // public
  return myGroupIds.value.has(String(r.groupId));
}

const visibleRooms = computed(() =>
  roomsWithCount.value.filter(canSeeRoom)
);

const filteredRooms = computed(() => {
  const q = searchQuery.value.trim().toLowerCase();
  if (!q) return visibleRooms.value;
  return visibleRooms.value.filter((r) => r.name.toLowerCase().includes(q));
});

const totalOnline = computed(() =>
  visibleRooms.value.reduce((sum, r) => sum + r.onlineCount, 0)
);
const activeRoomCount = computed(() =>
  visibleRooms.value.filter((r) => r.onlineCount > 0).length
);

function isOwner(room) {
  return currentUserId != null && String(room.ownerId) === String(currentUserId);
}

function initials(name) {
  if (!name) return '?';
  return name
    .split(' ')
    .map((n) => n[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();
}

const PALETTE = ['#007bff', '#27ae60', '#f2994a', '#d93838', '#9b51e0'];
function colorOf(name) {
  let hash = 0;
  for (let i = 0; i < (name || '').length; i++) {
    hash = name.charCodeAt(i) + ((hash << 5) - hash);
  }
  return PALETTE[Math.abs(hash) % PALETTE.length];
}

function enterRoom(id) {
  router.push({ name: 'study-room', params: { id } });
}

function openCreateModal() {
  showCreateModal.value = true;
  nextTick(() => nameInput.value?.focus());
}
function closeCreateModal() {
  showCreateModal.value = false;
}
function submitCreate() {
  const name = newRoom.value.name.trim();
  if (!name) {
    alert('Please enter a room name.');
    return;
  }

  clampCapacity();
  const cap = newRoom.value.capacity || 20;
  const groupId = newRoom.value.groupId;
  const selectedGroup = myGroups.value.find((g) => String(g.id) === String(groupId));

  studyRoomSocket.createRoom(
    {
      name,
      description: newRoom.value.description || 'A new study room.',
      capacity: cap,
      ownerId: currentUserId,
      groupId: groupId || null,
      groupName: selectedGroup ? selectedGroup.name : null,
    },
    (res) => {
      closeCreateModal();
      newRoom.value = { name: '', description: '', capacity: 20, groupId: null };
      capacityError.value = '';
      if (res && res.ok) {
        enterRoom(res.roomId);
      } else if (res && res.error) {
        alert(res.error);
      }
    }
  );
}

function confirmDeleteRoom(room) {
  if (!isOwner(room)) return;
  const occupied = room.onlineCount > 0;
  const msg = occupied
    ? `"${room.name}" still has ${room.onlineCount} person(s) inside. Delete it anyway? Everyone will be removed.`
    : `Delete "${room.name}"? This cannot be undone.`;
  if (!confirm(msg)) return;

  studyRoomSocket.deleteRoom(room.id, currentUserId, (res) => {
    if (res && res.ok) {
      rooms.value = rooms.value.filter((r) => String(r.id) !== String(room.id));
    } else {
      alert((res && res.error) || 'Failed to delete the room.');
    }
  });
}

async function loadMyGroups() {
  if (!currentUserId) return;
  try {
    myGroups.value = (await api.getUserGroups(currentUserId)) || [];
  } catch (e) {
    console.error('Failed to load groups:', e);
    myGroups.value = [];
  }
}

function onRoomsList(data) {
  rooms.value = data.rooms || [];
}

function onKeydown(e) {
  if (e.key === 'Escape') closeCreateModal();
}

onMounted(() => {
  studyRoomSocket.on(EVENTS.ROOMS_LIST, onRoomsList);
  studyRoomSocket.listRooms();
  loadMyGroups();
  document.addEventListener('keydown', onKeydown);
});

onBeforeUnmount(() => {
  studyRoomSocket.off(EVENTS.ROOMS_LIST, onRoomsList);
  document.removeEventListener('keydown', onKeydown);
});
</script>

<style scoped>
* {
  box-sizing: border-box;
}
.study-room-list {
  min-height: 100vh;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
  color: #334e68;
}

.page-header {
  max-width: 1100px;
  margin: 0 auto;
  padding: 36px 24px 20px;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}
.header-left h1 {
  margin: 0 0 6px 0;
  font-size: 28px;
  font-weight: 700;
  color: #102a43;
  letter-spacing: -0.3px;
}
.header-left .subtitle {
  font-size: 14px;
  color: #627d98;
  font-weight: 500;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.btn {
  padding: 9px 18px;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.15s ease-in-out;
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.btn-primary {
  background: #007bff;
  color: #ffffff;
  box-shadow: 0 2px 4px rgba(0, 123, 255, 0.15);
}
.btn-primary:hover {
  background: #0069d9;
}
.btn-ghost {
  background: #ffffff;
  color: #486581;
  border-color: #cbd5e1;
}
.btn-ghost:hover {
  background: #f8fafc;
  border-color: #94a3b8;
  color: #102a43;
}

.search-box {
  position: relative;
}
.search-box input {
  width: 240px;
  padding: 9px 14px;
  border-radius: 6px;
  border: 1px solid #cbd5e1;
  background: #ffffff;
  font-size: 14px;
  color: #334e68;
  outline: none;
  transition: all 0.15s;
  font-family: inherit;
}
.search-box input:focus {
  border-color: #007bff;
  box-shadow: 0 0 0 3px rgba(0, 123, 255, 0.1);
}

.overview-bar {
  max-width: 1100px;
  margin: 0 auto 12px;
  padding: 0 24px;
  display: flex;
  gap: 28px;
  align-items: center;
  font-size: 13px;
  color: #627d98;
  font-weight: 500;
}
.overview-bar strong {
  color: #102a43;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
}
.overview-bar .dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #27ae60;
  margin-right: 6px;
  box-shadow: 0 0 0 3px rgba(39, 174, 96, 0.15);
  animation: pulse 2s ease-in-out infinite;
}
@keyframes pulse {
  0%, 100% { box-shadow: 0 0 0 3px rgba(39, 174, 96, 0.15); }
  50% { box-shadow: 0 0 0 5px rgba(39, 174, 96, 0.05); }
}

.rooms-grid {
  max-width: 1100px;
  margin: 0 auto;
  padding: 12px 24px 60px;
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 18px;
}

.room-card {
  background: #ffffff;
  border: 1px solid #e2eaf2;
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(16, 42, 67, 0.03);
  padding: 20px 22px;
  cursor: pointer;
  transition: all 0.18s ease-in-out;
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-height: 150px;
  position: relative;
  overflow: hidden;
}
.room-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(16, 42, 67, 0.08);
  border-color: #c8d6e5;
}
.room-card:hover .room-name {
  color: #007bff;
}

.room-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}
.room-name {
  font-size: 16px;
  font-weight: 600;
  color: #102a43;
  line-height: 1.35;
  transition: color 0.15s;
  word-break: break-word;
}
.room-badge {
  flex-shrink: 0;
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 10px;
  background: #f0f4f8;
  color: #627d98;
  font-weight: 600;
}
.room-badge.live {
  background: #e3f9e5;
  color: #1f8b24;
}
.room-desc {
  font-size: 12.5px;
  color: #627d98;
  line-height: 1.5;
  display: -webkit-box;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 38px;
}
.room-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 12px;
  border-top: 1px solid #f0f4f8;
  margin-top: auto;
}

.avatar-stack {
  display: flex;
  align-items: center;
}
.avatar-stack .avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: 2px solid #ffffff;
  background: #007bff;
  color: #fff;
  font-size: 10px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-left: -6px;
}
.avatar-stack .avatar:first-child {
  margin-left: 0;
}
.avatar-stack .avatar.more {
  background: #f0f4f8;
  color: #486581;
}
.avatar-stack .avatar.empty-avatar {
  color: #94a3b8;
  font-size: 13px;
}
.member-count {
  font-size: 12px;
  color: #486581;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 4px;
  font-variant-numeric: tabular-nums;
}
.member-count .count-num {
  color: #102a43;
}

.create-card {
  border: 1.5px dashed #cbd5e1;
  box-shadow: none;
  align-items: center;
  justify-content: center;
  text-align: center;
  color: #627d98;
  gap: 10px;
}
.create-card:hover {
  border-color: #007bff;
  background: #f5f9ff;
  color: #007bff;
  transform: translateY(-2px);
}
.create-icon {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: #f0f4f8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  color: #486581;
  transition: all 0.18s;
}
.create-card:hover .create-icon {
  background: #007bff;
  color: #fff;
}
.create-label {
  font-size: 14px;
  font-weight: 600;
}
.create-hint {
  font-size: 12px;
  color: #94a3b8;
}

.modal-mask {
  position: fixed;
  z-index: 2000;
  top: 0;
  left: 0;
  width: 100%;
  height: 100%;
  background-color: rgba(16, 42, 67, 0.4);
  display: flex;
  align-items: center;
  justify-content: center;
}
.modal-container {
  width: 420px;
  max-width: 92%;
  background-color: #fff;
  border-radius: 12px;
  padding: 26px;
  border: 1px solid #e2eaf2;
  box-shadow: 0 12px 36px rgba(16, 42, 67, 0.15);
}
.modal-title {
  margin: 0 0 18px;
  font-size: 18px;
  font-weight: 600;
  color: #102a43;
}
.form-group {
  margin-bottom: 14px;
}
.form-group label {
  display: block;
  font-size: 12px;
  color: #627d98;
  margin-bottom: 6px;
  font-weight: 600;
  text-transform: uppercase;
}
.form-group input,
.form-group textarea {
  width: 100%;
  padding: 10px 12px;
  border-radius: 6px;
  border: 1px solid #cbd5e1;
  font-size: 14px;
  color: #334e68;
  outline: none;
  font-family: inherit;
  resize: none;
}
.form-group input:focus,
.form-group textarea:focus {
  border-color: #007bff;
  box-shadow: 0 0 0 3px rgba(0, 123, 255, 0.1);
}

.field-hint {
  font-size: 11.5px;
  color: #94a3b8;
  margin-top: 5px;
}
.field-hint.is-error {
  color: #d93838;
  font-weight: 600;
}
.select-input {
  width: 100%;
  padding: 10px 12px;
  border-radius: 6px;
  border: 1px solid #cbd5e1;
  font-size: 14px;
  color: #334e68;
  outline: none;
  font-family: inherit;
  background: #fff;
  cursor: pointer;
}
.select-input:focus {
  border-color: #007bff;
  box-shadow: 0 0 0 3px rgba(0, 123, 255, 0.1);
}

.delete-room-btn {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  border: none;
  background: #f0f4f8;
  color: #94a3b8;
  font-size: 16px;
  line-height: 1;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: all 0.15s;
  z-index: 2;
}
.room-card:hover .delete-room-btn {
  opacity: 1;
}
.delete-room-btn:hover {
  background: #d93838;
  color: #fff;
}

.room-tag {
  font-size: 11px;
  font-weight: 600;
  padding: 3px 8px;
  border-radius: 6px;
  align-self: flex-start;
}
.group-tag {
  background: #eef2ff;
  color: #4f46e5;
}
.full-tag {
  font-size: 9px;
  font-weight: 700;
  color: #d93838;
  background: #ffe3e3;
  padding: 1px 5px;
  border-radius: 4px;
  margin-left: 4px;
  letter-spacing: 0.3px;
}
.modal-footer {
  display: flex;
  gap: 10px;
  justify-content: flex-end;
  margin-top: 20px;
}

@media (max-width: 600px) {
  .page-header {
    padding: 24px 16px 14px;
  }
  .header-left h1 {
    font-size: 22px;
  }
  .header-right {
    width: 100%;
  }
  .search-box {
    flex: 1;
  }
  .search-box input {
    width: 100%;
  }
  .rooms-grid {
    grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
    gap: 12px;
    padding: 12px 16px 40px;
  }
  .room-card {
    padding: 16px;
    min-height: 130px;
  }
  .overview-bar {
    padding: 0 16px;
    gap: 16px;
    font-size: 12px;
  }
}
</style>