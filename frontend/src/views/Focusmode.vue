<template>
  <div class="focus-mode-wrapper">
    <div class="focus-page">

      <div class="left-column">
        <section class="clock-section">
          <div class="clock-time">{{ clockTime }}</div>
          <div class="clock-date">{{ clockDate }}</div>
        </section>

        <section class="pomodoro-card">
          <div class="phase-tag" :class="phaseClass">{{ phaseLabel }}</div>

          <div class="ring-wrapper">
            <svg class="ring" viewBox="0 0 220 220">
              <circle class="ring-bg" cx="110" cy="110" r="100"></circle>
              <circle
                class="ring-progress"
                :class="phaseClass"
                cx="110" cy="110" r="100"
                :stroke-dasharray="ringCircumference"
                :stroke-dashoffset="ringOffset"
              ></circle>
            </svg>
            <div class="ring-center">
              <div class="time-display">{{ formattedRemaining }}</div>
            </div>
          </div>

          <div class="controls">
            <button
              class="btn btn-primary"
              :class="{ 'btn-pause': isRunning }"
              @click="toggleRun"
            >
              {{ isRunning ? 'Pause' : (remaining === totalSeconds ? 'Start' : 'Resume') }}
            </button>
            <button class="btn btn-ghost" @click="resetTimer">Reset</button>
            <button
              v-if="phase === 'focus'"
              class="btn btn-ghost btn-danger"
              @click="handleEndClick"
              :disabled="remaining === totalSeconds"
            >
              End
            </button>
            <button
              v-else
              class="btn btn-skip"
              @click="skipBreak"
            >
              Start Focusing
            </button>
          </div>

          <div class="settings">
            <div class="setting-item">
              <label>Focus Duration</label>
              <div class="adjuster">
                <button @click="adjust('focus', -1)" :disabled="isRunning">−</button>
                <span>{{ settings.focusMinutes }} min</span>
                <button @click="adjust('focus', 1)" :disabled="isRunning">+</button>
              </div>
            </div>
            <div class="setting-item">
              <label>Break Duration</label>
              <div class="adjuster">
                <button @click="adjust('break', -1)" :disabled="isRunning">−</button>
                <span>{{ settings.breakMinutes }} min</span>
                <button @click="adjust('break', 1)" :disabled="isRunning">+</button>
              </div>
            </div>
          </div>
        </section>
      </div>

      <div class="right-column">
        <section class="stats-card">
          <h3 class="stats-title">Today's Progress</h3>

          <div class="stats-container">
            <div class="stat-box">
              <div class="stat-value">{{ stats.pomodoros }}</div>
              <div class="stat-label">🍅 Pomodoros</div>
            </div>

            <div class="stat-box">
              <div class="stat-value">{{ stats.totalMinutes }}</div>
              <div class="stat-label">⏱️ Focus Minutes</div>
            </div>
          </div>

          <button v-if="stats.pomodoros > 0 || stats.totalMinutes > 0" class="link-btn" @click="clearStats">
            Clear Records
          </button>
        </section>
      </div>

      <div v-if="showEndModal" class="modal-mask">
        <div class="modal-container">
          <h3 class="modal-title">Interrupt Focus Session</h3>
          <div class="modal-body">
            You have been focused for <strong>{{ elapsedMinutes }}</strong> minute(s).<br>
            How would you like to handle the elapsed time?
          </div>
          <div class="modal-footer">
            <button class="btn btn-modal-danger" @click="confirmAbandon">Discard</button>
            <button class="btn btn-primary" @click="confirmRecordEarly" :disabled="elapsedMinutes < 1">
              Record Minutes
            </button>
            <button class="btn btn-ghost" @click="closeEndModal">Cancel</button>
          </div>
        </div>
      </div>

      <div v-if="notification.show" class="notification">
        <div class="notif-icon">{{ notification.icon }}</div>
        <div>
          <div class="notif-title">{{ notification.title }}</div>
          <div class="notif-sub">{{ notification.sub }}</div>
        </div>
        <button class="notif-action" @click="dismissNotification">Got it</button>
      </div>

    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'

// Real-time Clock
const now = ref(new Date())
let clockTimer = null

const clockTime = computed(() => {
  const d = now.value
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
})
const clockDate = computed(() => {
  const d = now.value
  const options = { weekday: 'long', year: 'numeric', month: 'long', day: 'numeric' }
  return d.toLocaleDateString('en-US', options)
})

// Pomodoro State
const SETTINGS_KEY = 'focus_settings_v1'
const STATS_KEY_PREFIX = 'focus_stats_'

const settings = ref({ focusMinutes: 25, breakMinutes: 5 })
const phase = ref('focus')
const isRunning = ref(false)

const remaining = ref(25 * 60)
let expectedEndTime = null
let pauseLeftSeconds = null
let countdownTimer = null

const showEndModal = ref(false)

const totalSeconds = computed(() =>
  phase.value === 'focus'
    ? settings.value.focusMinutes * 60
    : settings.value.breakMinutes * 60
)

const elapsedMinutes = computed(() => {
  if (phase.value !== 'focus') return 0
  const passedSeconds = totalSeconds.value - remaining.value
  return Math.floor(passedSeconds / 60)
})

const formattedRemaining = computed(() => {
  const m = Math.floor(remaining.value / 60)
  const s = remaining.value % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

const phaseLabel = computed(() =>
  phase.value === 'focus' ? '🍅 Focusing' : '☕ Break Time'
)
const phaseClass = computed(() => `phase-${phase.value}`)

const ringCircumference = 2 * Math.PI * 100
const ringOffset = computed(() => {
  const progress = 1 - remaining.value / totalSeconds.value
  return ringCircumference * progress
})

const stats = ref({ pomodoros: 0, totalMinutes: 0 })

function todayKey() {
  const d = new Date()
  const pad = (n) => String(n).padStart(2, '0')
  return `${STATS_KEY_PREFIX}${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

function loadStats() {
  try {
    const raw = localStorage.getItem(todayKey())
    if (raw) stats.value = JSON.parse(raw)
  } catch (e) {}
}

function saveStats() {
  try {
    localStorage.setItem(todayKey(), JSON.stringify(stats.value))
  } catch (e) {}
}

function clearStats() {
  if (confirm("Are you sure you want to clear today's records?")) {
    stats.value = { pomodoros: 0, totalMinutes: 0 }
    saveStats()
  }
}

function loadSettings() {
  try {
    const raw = localStorage.getItem(SETTINGS_KEY)
    if (raw) {
      const s = JSON.parse(raw)
      if (s.focusMinutes) settings.value.focusMinutes = s.focusMinutes
      if (s.breakMinutes) settings.value.breakMinutes = s.breakMinutes
    }
  } catch (e) {}
}

function saveSettings() {
  try {
    localStorage.setItem(SETTINGS_KEY, JSON.stringify(settings.value))
  } catch (e) {}
}

watch(settings, saveSettings, { deep: true })

function toggleRun() {
  if (isRunning.value) pause()
  else start()
}

function start() {
  if (isRunning.value) return
  isRunning.value = true

  if (pauseLeftSeconds !== null) {
    expectedEndTime = Date.now() + pauseLeftSeconds * 1000
  } else {
    expectedEndTime = Date.now() + remaining.value * 1000
  }

  countdownTimer = setInterval(tick, 200)
}

function pause() {
  if (!isRunning.value) return
  isRunning.value = false
  clearInterval(countdownTimer)
  countdownTimer = null
  pauseLeftSeconds = remaining.value
}

function resetTimer() {
  pause()
  pauseLeftSeconds = null
  expectedEndTime = null
  remaining.value = totalSeconds.value
}

function closeEndModal() {
  showEndModal.value = false
  start()
}

function confirmAbandon() {
  showEndModal.value = false
  resetTimer()
}

function confirmRecordEarly() {
  showEndModal.value = false
  const mins = elapsedMinutes.value
  if (mins >= 1) {
    stats.value.totalMinutes += mins
    stats.value.pomodoros += 1
    saveStats()
  }
  resetTimer()
}

// Skip the break and jump straight into a fresh focus session.
function skipBreak() {
  pause()
  pauseLeftSeconds = null
  expectedEndTime = null
  phase.value = 'focus'
  remaining.value = totalSeconds.value
  dismissNotification()
  start()
}

function tick() {
  const diff = Math.round((expectedEndTime - Date.now()) / 1000)

  if (diff <= 0) {
    remaining.value = 0
    onPhaseComplete()
  } else {
    remaining.value = diff
  }
}

function onPhaseComplete() {
  pause()
  pauseLeftSeconds = null
  expectedEndTime = null

  if (phase.value === 'focus') {
    stats.value.pomodoros++
    stats.value.totalMinutes += settings.value.focusMinutes
    saveStats()
    notify('focus-done')
    phase.value = 'break'
  } else {
    notify('break-done')
    phase.value = 'focus'
  }
  remaining.value = totalSeconds.value
}

function handleEndClick() {
  pause()
  showEndModal.value = true
}

function adjust(kind, delta) {
  if (kind === 'focus') {
    const v = settings.value.focusMinutes + delta
    if (v >= 1 && v <= 90) {
      settings.value.focusMinutes = v
      if (phase.value === 'focus') {
        remaining.value = v * 60
        pauseLeftSeconds = remaining.value
      }
    }
  } else {
    const v = settings.value.breakMinutes + delta
    if (v >= 1 && v <= 60) {
      settings.value.breakMinutes = v
      if (phase.value === 'break') {
        remaining.value = v * 60
        pauseLeftSeconds = remaining.value
      }
    }
  }
}

const notification = ref({ show: false, type: '', icon: '', title: '', sub: '' })

function notify(kind) {
  if (kind === 'focus-done') {
    notification.value = {
      show: true, type: 'success',
      icon: '🎉', title: 'Focus Completed!',
      sub: `Take a ${settings.value.breakMinutes}-minute break now.`
    }
  } else {
    notification.value = {
      show: true, type: 'info',
      icon: '🍅', title: 'Break is Over',
      sub: 'Ready to start your next session?'
    }
  }
  playBeep()
  showBrowserNotification(notification.value.title, notification.value.sub)
}

function dismissNotification() {
  notification.value.show = false
}

function playBeep() {
  try {
    const ctx = new (window.AudioContext || window.webkitAudioContext)()
    const osc = ctx.createOscillator()
    const gain = ctx.createGain()
    osc.connect(gain); gain.connect(ctx.destination)
    osc.frequency.value = 880
    gain.gain.setValueAtTime(0.2, ctx.currentTime)
    gain.gain.exponentialRampToValueAtTime(0.001, ctx.currentTime + 0.5)
    osc.start(); osc.stop(ctx.currentTime + 0.5)
  } catch (e) {}
}

function showBrowserNotification(title, body) {
  if (!('Notification' in window)) return
  if (Notification.permission === 'granted') {
    new Notification(title, { body })
  } else if (Notification.permission !== 'denied') {
    Notification.requestPermission()
  }
}

onMounted(() => {
  loadSettings()
  loadStats()
  remaining.value = totalSeconds.value
  clockTimer = setInterval(() => { now.value = new Date() }, 1000)
  if ('Notification' in window && Notification.permission === 'default') {
    Notification.requestPermission()
  }
})

onBeforeUnmount(() => {
  clearInterval(clockTimer)
  clearInterval(countdownTimer)
})
</script>

<style scoped>
* { box-sizing: border-box; }

.focus-mode-wrapper {
  flex: 1;
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif;
  color: #334e68;
  padding: 24px 0;
}

.focus-page {
  width: 100%;
  max-width: 1050px;
  padding: 0 24px;
  display: flex;
  gap: 36px;
  align-items: stretch;
}

.left-column {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.right-column {
  width: 280px;
  flex-shrink: 0;
  display: flex;
}

.clock-section {
  text-align: center;
}
.clock-time {
  font-size: 76px;
  font-weight: 700;
  letter-spacing: 1px;
  color: #102a43;
  font-variant-numeric: tabular-nums;
  line-height: 1;
}
.clock-date {
  margin-top: 8px;
  color: #627d98;
  font-size: 14px;
  font-weight: 500;
}

.pomodoro-card {
  background: linear-gradient(to bottom, #FFFFFF 0%, #F8FBFF 100%);
  border: 2px solid rgba(71, 169, 249, 0.8);
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(33, 150, 243, 0.1);
  padding: 24px 28px;
  text-align: center;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  flex: 1;
}

.stats-card {
  background: linear-gradient(to bottom, #FFFFFF 0%, #F8FBFF 100%);
  border: 2px solid rgba(71, 169, 249, 0.8);
  border-radius: 16px;
  box-shadow: 0 4px 16px rgba(33, 150, 243, 0.1);
  padding: 28px 24px;
  text-align: center;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  width: 100%;
}

.phase-tag {
  display: inline-block;
  align-self: center;
  padding: 6px 20px;
  border-radius: 20px;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.5px;
  margin-bottom: 16px;
}
.phase-tag.phase-focus { background: #ffe3e3; color: #d93838; }
.phase-tag.phase-break { background: #e3f9e5; color: #1f8b24; }

.ring-wrapper {
  position: relative;
  width: 240px;
  height: 240px;
  margin: 0 auto 20px;
}
.ring { width: 100%; height: 100%; transform: rotate(-90deg); }
.ring-bg { fill: none; stroke: #f0f4f8; stroke-width: 7; }
.ring-progress {
  fill: none; stroke-width: 7; stroke-linecap: round;
  transition: stroke-dashoffset 0.5s linear;
}
.ring-progress.phase-focus { stroke: #2196F3; }
.ring-progress.phase-break { stroke: #27ae60; }

.ring-center {
  position: absolute; inset: 0;
  display: flex; align-items: center; justify-content: center;
}
.time-display {
  font-size: 58px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  color: #102a43;
  letter-spacing: -1px;
}

.controls {
  display: flex; gap: 12px; justify-content: center;
  margin-bottom: 24px;
}
.btn {
  padding: 9px 22px;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  border: 1px solid transparent;
  cursor: pointer;
  transition: all 0.15s ease-in-out;
}
.btn-primary {
  background: linear-gradient(135deg, #2196F3 0%, #1976D2 100%);
  color: #ffffff;
  min-width: 90px;
  box-shadow: 0 4px 12px rgba(33, 150, 243, 0.3);
}
.btn-primary:hover { background: linear-gradient(135deg, #1976D2 0%, #1565C0 100%); box-shadow: 0 6px 16px rgba(33, 150, 243, 0.4); }

.btn-pause { background: #f2994a; color: #fff; box-shadow: 0 2px 4px rgba(242, 153, 74, 0.15); }
.btn-pause:hover { background: #e08735; }

.btn-ghost {
  background: #ffffff;
  color: #486581;
  border-color: #cbd5e1;
}
.btn-ghost:hover { background: #f8fafc; border-color: #94a3b8; color: #102a43; }

.btn-danger { color: #d93838; border-color: #f5c2c2; background: #fff; }
.btn-danger:hover { background: #fff5f5; border-color: #d93838; }
.btn-danger:disabled { color: #bac7d5; background: #f0f4f8; border-color: #e2e8f0; cursor: not-allowed; box-shadow: none; }

.btn-skip {
  background: linear-gradient(135deg, #27ae60 0%, #1f8b24 100%);
  color: #fff;
  border-color: #1f8b24;
  box-shadow: 0 2px 8px rgba(39, 174, 96, 0.3);
}
.btn-skip:hover { background: linear-gradient(135deg, #1f8b24 0%, #197a1e 100%); box-shadow: 0 4px 12px rgba(39, 174, 96, 0.4); }

/* Duration Adjustments */
.settings {
  display: grid; grid-template-columns: 1fr 1fr;
  gap: 16px; padding-top: 18px;
  border-top: 1px solid #e4e9f0;
}
.setting-item label {
  display: block; font-size: 12px;
  color: #627d98; margin-bottom: 6px;
  font-weight: 500;
}
.adjuster {
  display: flex; align-items: center;
  justify-content: center; gap: 10px;
}
.adjuster button {
  width: 26px; height: 26px;
  border-radius: 4px;
  border: 1px solid #cbd5e1;
  background: #fff; cursor: pointer;
  font-size: 14px; color: #486581;
  display: flex; align-items: center; justify-content: center;
  transition: all 0.15s;
}
.adjuster button:hover:not(:disabled) {
  background: #2196F3; color: #fff; border-color: #2196F3;
}
.adjuster button:disabled { opacity: 0.4; cursor: not-allowed; }
.adjuster span {
  font-size: 13px; font-weight: 600; min-width: 55px; color: #102a43;
}

/* Right Stats Panel */
.stats-title {
  margin: 0 0 10px 0;
  font-size: 16px; font-weight: 700; color: #1565C0;
  border-bottom: 1px solid #e4e9f0;
  padding-bottom: 12px;
  letter-spacing: 0.3px;
}
.stats-container {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 32px;
  flex: 1;
}
.stat-box {
  text-align: center;
}
.stat-value {
  font-size: 44px; font-weight: 800;
  background: linear-gradient(135deg, #1976D2 0%, #2196F3 100%);
  -webkit-background-clip: text;
  -webkit-text-fill-color: transparent;
  background-clip: text;
  line-height: 1;
}
.stat-label {
  margin-top: 8px; font-size: 12px; color: #627d98; font-weight: 600; text-transform: uppercase; letter-spacing: 0.8px;
}
.link-btn {
  align-self: center; margin-top: auto; background: none; border: none;
  color: #627d98; font-size: 13px; cursor: pointer; font-weight: 500;
}
.link-btn:hover { color: #d93838; text-decoration: underline; }

/* Custom Modal */
.modal-mask {
  position: fixed; z-index: 2000; top: 0; left: 0;
  width: 100%; height: 100%;
  background-color: rgba(16, 42, 67, 0.4);
  display: flex; align-items: center; justify-content: center;
}
.modal-container {
  width: 380px; background-color: #fff;
  border-radius: 12px; padding: 24px;
  border: 1px solid #e2eaf2;
  box-shadow: 0 12px 36px rgba(16, 42, 67, 0.15);
  text-align: center;
}
.modal-title { margin: 0 0 10px; font-size: 17px; font-weight: 600; color: #102a43; }
.modal-body { color: #486581; margin-bottom: 20px; font-size: 14px; line-height: 1.5; }
.modal-footer { display: flex; gap: 10px; justify-content: center; }
.btn-modal-danger { background: #fff5f5; color: #d93838; border: 1px solid #f5c2c2; }
.btn-modal-danger:hover { background: #d93838; color: #fff; border-color: #d93838; }

/* Notification */
.notification {
  position: fixed; top: 20px; left: 50%;
  transform: translateX(-50%);
  display: flex; align-items: center; gap: 12px;
  padding: 12px 20px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid #e2eaf2;
  box-shadow: 0 8px 24px rgba(16, 42, 67, 0.08);
  z-index: 2500;
  max-width: 90%;
}
.notif-icon { font-size: 20px; }
.notif-title { font-weight: 600; color: #102a43; font-size: 14px; }
.notif-sub { font-size: 12px; color: #627d98; margin-top: 1px; }
.notif-action {
  margin-left: 14px; padding: 5px 10px;
  background: #2196F3; color: #fff;
  border: none; border-radius: 4px;
  cursor: pointer; font-size: 12px; font-weight: 500;
}

@media (max-width: 850px) {
  .focus-mode-wrapper { height: auto; }
  .focus-page { flex-direction: column; align-items: center; gap: 24px; padding: 20px 16px; }
  .left-column { width: 100%; }
  .clock-time { font-size: 56px; }
  .right-column { width: 100%; max-width: 500px; height: 320px; }
}
</style>