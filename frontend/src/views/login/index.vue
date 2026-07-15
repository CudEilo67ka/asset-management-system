<template>
  <div class="auth-wrapper" :class="{ 'mode-register': isRegister }">
    <div class="auth-noise"></div>

    <section class="visual-panel">
      <div class="bg-text">{{ isRegister ? 'SYS' : 'AMS' }}</div>
      <div class="scanline"></div>

      <div class="visual-header">
        <div class="status-indicator">
          <span class="status-dot"></span>
          <span>System Operational</span>
        </div>
        <h1>{{ isRegister ? 'Register Your' : 'Fixed Assets' }}<br>{{ isRegister ? 'Account.' : 'Control Center.' }}</h1>
        <p class="hero-desc">
          资产管理系统<br>
          ENTERPRISE ASSET LIFECYCLE MANAGEMENT
        </p>
      </div>

      <div class="visual-footer">
        <div class="stat-row">
          <span>SERVER_STATUS</span>
          <strong>ONLINE</strong>
        </div>
        <div class="stat-row">
          <span>LOCAL_TIME</span>
          <strong>{{ clock }}</strong>
        </div>
      </div>
    </section>

    <section class="form-panel">
      <div class="form-container">
        <Transition name="auth-content" mode="out-in">
          <div v-if="!isRegister" key="login" class="content-view">
            <div class="form-heading">
              <p class="eyebrow">AUTH PORTAL / LOGIN</p>
              <h2>欢迎回来</h2>
              <span>登录以访问系统</span>
            </div>

            <div class="tabs-header">
              <button type="button" class="tab-active">用户登录 <small>01</small></button>
            </div>

            <form class="auth-form" @submit.prevent="handleLogin">
              <label class="input-group">
                <span>登录用户名 <small>/ USERNAME</small></span>
                <input v-model.trim="loginForm.username" type="text" autocomplete="username" placeholder="请输入登录用户名" required>
              </label>

              <label class="input-group">
                <span>密码 <small>/ PASSWORD</small></span>
                <input v-model="loginForm.password" type="password" autocomplete="current-password" placeholder="请输入密码" required>
              </label>

              <div class="form-row">
                <label class="checkbox-label">
                  <input v-model="rememberMe" type="checkbox">
                  <span class="checkbox-box"><i></i></span>
                  <em>记住登录状态</em>
                </label>
              </div>

              <button type="submit" class="submit-btn" :disabled="loading">
                <span>{{ loading ? '验证中...' : '验证登录' }}</span>
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M14 5l7 7m0 0l-7 7m7-7H3" /></svg>
              </button>
            </form>

            <div class="switch-area">
              <button type="button" class="switch-link" @click="toggleMode(true)">
                还没有账号？ <strong>注册新账号</strong>
              </button>
            </div>
          </div>

          <div v-else key="register" class="content-view">
            <div class="form-heading compact">
              <p class="eyebrow">AUTH PORTAL / REGISTER</p>
              <h2>注册账号</h2>
              <span>注册后自动登录</span>
            </div>

            <form class="auth-form compact" @submit.prevent="handleRegister">
              <div class="input-grid">
                <label class="input-group">
                  <span>姓名 <small>/ NAME</small></span>
                  <input v-model.trim="registerForm.realName" type="text" autocomplete="name" placeholder="真实姓名" required>
                </label>
                <label class="input-group">
                  <span>登录账号 <small>/ ID</small></span>
                  <input v-model.trim="registerForm.username" type="text" autocomplete="username" placeholder="4-20位英文数字组合" required minlength="4" maxlength="20">
                </label>
              </div>

              <label class="input-group">
                <span>电子邮箱 <small>/ EMAIL</small></span>
                <input v-model.trim="registerForm.email" type="email" autocomplete="email" placeholder="corp@company.inc">
              </label>

              <label class="input-group">
                <span>手机号 <small>/ MOBILE</small></span>
                <input v-model.trim="registerForm.phone" type="tel" autocomplete="tel" placeholder="11位手机号">
              </label>

              <div class="input-grid">
                <label class="input-group">
                  <span>初始密码 <small>/ KEY</small></span>
                  <input v-model="registerForm.password" type="password" autocomplete="new-password" placeholder="不少于 8 位" required minlength="8">
                </label>
                <label class="input-group">
                  <span>确认密码 <small>/ CONFIRM</small></span>
                  <input v-model="registerForm.confirmPassword" type="password" autocomplete="new-password" placeholder="再次输入密码" required minlength="8">
                </label>
              </div>

              <button type="submit" class="submit-btn submit-btn--light" :disabled="loading">
                <span>{{ loading ? '创建中...' : '创建账户' }}</span>
                <svg viewBox="0 0 24 24" aria-hidden="true"><path d="M18 9v3m0 0v3m0-3h3m-3 0h-3m-2-5a4 4 0 11-8 0 4 4 0 018 0zM3 20a6 6 0 0112 0v1H3v-1z" /></svg>
              </button>
            </form>

            <div class="switch-area">
              <button type="button" class="switch-link" @click="toggleMode(false)">
                已有账号？ <strong>返回登录界面</strong>
              </button>
            </div>
          </div>
        </Transition>

        <footer class="footer-info">
          <span>© 2026 / ASSET MANAGEMENT</span>
          <span>V1.0.7_SHOW</span>
        </footer>
      </div>
    </section>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '../../stores/auth'
import { usePermissionStore } from '../../stores/permission'

const router = useRouter()
const route = useRoute()
const authStore = useAuthStore()
const permissionStore = usePermissionStore()

const isRegister = ref(false)
const rememberMe = ref(true)
const loading = ref(false)
const clock = ref('00:00:00')
let timer = null

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ realName: '', username: '', email: '', phone: '', password: '', confirmPassword: '' })

const updateClock = () => {
  const now = new Date()
  clock.value = [now.getHours(), now.getMinutes(), now.getSeconds()].map(n => String(n).padStart(2, '0')).join(':')
}

const targetPath = () => {
  const redirect = route.query.redirect
  return typeof redirect === 'string' && redirect.startsWith('/') ? redirect : authStore.defaultPath
}

const enterSystem = async (message) => {
  if (authStore.user) permissionStore.setFromUser(authStore.user)
  ElMessage.success(message)
  await router.replace(targetPath())
}

const toggleMode = (toRegister) => {
  if (loading.value) return
  isRegister.value = toRegister
}

const handleLogin = async () => {
  loading.value = true
  try {
    await authStore.login({ username: loginForm.username, password: loginForm.password }, rememberMe.value)
    await enterSystem('登录成功')
  } finally {
    loading.value = false
  }
}

const handleRegister = async () => {
  if (registerForm.password !== registerForm.confirmPassword) {
    ElMessage.warning('两次输入的密码不一致')
    return
  }
  loading.value = true
  try {
    await authStore.register({
      username: registerForm.username,
      password: registerForm.password,
      realName: registerForm.realName,
      email: registerForm.email,
      phone: registerForm.phone
    })
    await enterSystem('注册成功，已自动登录')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  updateClock()
  timer = setInterval(updateClock, 1000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.auth-wrapper {
  position: relative;
  display: flex;
  width: 100%;
  min-height: 100vh;
  overflow: hidden;
  background: var(--bg);
  color: var(--text);
}

.auth-noise {
  position: fixed;
  inset: 0;
  z-index: 80;
  pointer-events: none;
  opacity: .04;
  background-image: url("data:image/svg+xml,%3Csvg viewBox='0 0 200 200' xmlns='http://www.w3.org/2000/svg'%3E%3Cfilter id='noiseFilter'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.8' numOctaves='3' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='100%25' height='100%25' filter='url(%23noiseFilter)'/%3E%3C/svg%3E");
}

.visual-panel,
.form-panel {
  width: 50%;
  min-height: 100vh;
  transition: transform .9s cubic-bezier(.7, 0, .2, 1), border-color .9s cubic-bezier(.7, 0, .2, 1);
}

.visual-panel {
  position: relative;
  z-index: 3;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  padding: clamp(42px, 5vw, 72px);
  overflow: hidden;
  border-right: 1px solid var(--line);
  background: var(--surface);
}

.form-panel {
  position: relative;
  z-index: 2;
  display: flex;
  background: var(--bg);
}

.mode-register .visual-panel {
  transform: translateX(100%);
  border-right-color: transparent;
  border-left: 1px solid var(--line);
}

.mode-register .form-panel {
  transform: translateX(-100%);
}

.bg-text {
  position: absolute;
  top: 50%;
  right: -6%;
  z-index: 0;
  transform: translateY(-50%);
  color: #141414;
  font-family: var(--font-display);
  font-size: clamp(180px, 28vw, 360px);
  font-weight: 900;
  line-height: .8;
  letter-spacing: -.09em;
  user-select: none;
  transition: left .9s cubic-bezier(.7, 0, .2, 1), right .9s cubic-bezier(.7, 0, .2, 1);
}

.mode-register .bg-text {
  right: auto;
  left: -8%;
}

.scanline {
  position: absolute;
  left: 0;
  z-index: 1;
  width: 100%;
  height: 1px;
  background: rgba(255, 255, 255, .08);
  animation: scanline 10s linear infinite;
}

@keyframes scanline {
  0% { top: 0%; opacity: 0; }
  10% { opacity: 1; }
  100% { top: 100%; opacity: 0; }
}

.visual-header,
.visual-footer {
  position: relative;
  z-index: 2;
  transition: align-items .9s cubic-bezier(.7, 0, .2, 1), text-align .9s cubic-bezier(.7, 0, .2, 1);
}

.visual-header {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
}

.mode-register .visual-header,
.mode-register .visual-footer {
  align-items: flex-end;
  text-align: right;
}

.status-indicator {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 26px;
  color: var(--accent);
  font-family: var(--font-mono);
  font-size: 10px;
  font-weight: 800;
  letter-spacing: .22em;
  text-transform: uppercase;
}

.status-dot {
  width: 10px;
  height: 10px;
  background: var(--accent);
  animation: pulse-dot 1.4s ease-in-out infinite;
}

.visual-header h1 {
  margin: 0;
  font-size: clamp(52px, 6vw, 86px);
  line-height: .88;
}

.hero-desc {
  max-width: 380px;
  margin: 28px 0 0;
  padding-left: 18px;
  border-left: 1px solid var(--line);
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 12px;
  line-height: 1.8;
  transition: padding .9s cubic-bezier(.7, 0, .2, 1), border .9s cubic-bezier(.7, 0, .2, 1);
}

.mode-register .hero-desc {
  padding-right: 18px;
  padding-left: 0;
  border-right: 1px solid var(--line);
  border-left: 0;
}

.visual-footer {
  display: flex;
  flex-direction: column;
  gap: 12px;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: .12em;
}

.stat-row {
  display: flex;
  justify-content: space-between;
  gap: 24px;
  width: min(340px, 100%);
  padding-bottom: 8px;
  border-bottom: 1px solid var(--line);
}

.stat-row strong {
  color: var(--success);
  font-weight: 800;
}

.stat-row:last-child strong {
  color: var(--text);
}

.form-container {
  position: relative;
  display: flex;
  flex: 1;
  flex-direction: column;
  justify-content: center;
  width: min(560px, 100%);
  margin: 0 auto;
  padding: 42px clamp(28px, 6vw, 72px);
}

.content-view {
  width: 100%;
}

.auth-content-enter-active,
.auth-content-leave-active {
  transition: opacity .42s ease, transform .42s cubic-bezier(.7, 0, .2, 1);
}

.auth-content-enter-from,
.auth-content-leave-to {
  opacity: 0;
  transform: translateY(18px);
}

.form-heading {
  margin-bottom: 44px;
}

.form-heading.compact {
  margin-bottom: 30px;
}

.form-heading h2 {
  margin: 0 0 12px;
  color: var(--text);
  font-family: var(--font-display);
  font-size: clamp(42px, 5vw, 58px);
  line-height: .92;
  letter-spacing: -.06em;
}

.form-heading span {
  color: var(--subtle);
  font-size: 15px;
}

.tabs-header {
  display: flex;
  gap: 36px;
  margin-bottom: 36px;
  border-bottom: 1px solid var(--line);
}

.tab-active {
  padding: 0 0 16px;
  border: 0;
  border-bottom: 2px solid var(--accent);
  background: transparent;
  color: var(--text);
  font-size: 12px;
  font-weight: 900;
  letter-spacing: .18em;
}

.tab-active small {
  margin-left: 8px;
  opacity: .35;
  font-family: var(--font-mono);
}

.auth-form {
  display: grid;
  gap: 22px;
}

.auth-form.compact {
  gap: 16px;
}

.input-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.input-group {
  display: grid;
  gap: 9px;
}

.input-group > span {
  color: var(--subtle);
  font-size: 11px;
  font-weight: 900;
  letter-spacing: .16em;
  text-transform: uppercase;
}

.input-group small {
  margin-left: 6px;
  opacity: .55;
  font-family: var(--font-mono);
  font-size: 9px;
}

.input-group input {
  width: 100%;
  min-height: 54px;
  border: 1px solid var(--line);
  background: var(--surface-2);
  color: var(--text);
  padding: 0 16px;
  font-size: 15px;
  transition: border-color 150ms, background-color 150ms;
}

.input-group input::placeholder {
  color: #525252;
}

.input-group input:focus {
  border-color: var(--accent);
  background: #141414;
  outline: none;
}

.input-group input:-webkit-autofill {
  -webkit-box-shadow: 0 0 0 30px #171717 inset !important;
  -webkit-text-fill-color: white !important;
}

.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 11px;
}

.checkbox-label {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  cursor: pointer;
}

.checkbox-label input {
  position: absolute;
  opacity: 0;
  pointer-events: none;
}

.checkbox-box {
  display: grid;
  place-items: center;
  width: 15px;
  height: 15px;
  border: 1px solid var(--line);
  transition: border-color 150ms;
}

.checkbox-box i {
  width: 8px;
  height: 8px;
  background: var(--accent);
  opacity: 0;
  transition: opacity 150ms;
}

.checkbox-label:hover .checkbox-box,
.checkbox-label input:focus-visible + .checkbox-box {
  border-color: var(--accent);
}

.checkbox-label input:checked + .checkbox-box i {
  opacity: 1;
}

.checkbox-label em {
  font-style: normal;
}

.mode-hint {
  letter-spacing: .16em;
}

.submit-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  width: 100%;
  min-height: 62px;
  border: 0;
  background: var(--accent);
  color: #fff;
  font-size: 14px;
  font-weight: 900;
  letter-spacing: .22em;
  text-transform: uppercase;
  cursor: pointer;
  transition: background-color 150ms, color 150ms, opacity 150ms;
}

.submit-btn:hover:not(:disabled) {
  background: var(--accent-2);
}

.submit-btn:disabled {
  cursor: not-allowed;
  opacity: .58;
}

.submit-btn svg {
  width: 18px;
  height: 18px;
  fill: none;
  stroke: currentColor;
  stroke-width: 2;
  stroke-linecap: round;
  stroke-linejoin: round;
  transition: transform 150ms;
}

.submit-btn:hover:not(:disabled) svg {
  transform: translateX(4px);
}

.submit-btn--light {
  background: var(--text);
  color: var(--bg);
}

.submit-btn--light:hover:not(:disabled) {
  background: var(--accent);
  color: #fff;
}

.switch-area {
  margin-top: 34px;
  text-align: center;
}

.switch-link {
  border: 0;
  background: transparent;
  color: var(--subtle);
  font-size: 11px;
  letter-spacing: .16em;
  cursor: pointer;
  transition: color 150ms;
}

.switch-link:hover {
  color: var(--accent);
}

.switch-link strong {
  padding-bottom: 3px;
  border-bottom: 1px solid rgba(255, 61, 0, .35);
  color: inherit;
}

.footer-info {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  margin-top: 54px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
  color: var(--subtle);
  font-family: var(--font-mono);
  font-size: 10px;
  letter-spacing: .16em;
  text-transform: uppercase;
}

@keyframes pulse-dot {
  0%, 100% { opacity: 1; }
  50% { opacity: .35; }
}

@media (max-width: 980px) {
  .auth-wrapper {
    display: block;
    min-height: 100vh;
    overflow-y: auto;
  }

  .visual-panel,
  .form-panel {
    width: 100%;
    min-height: auto;
    transform: none !important;
  }

  .visual-panel {
    min-height: 330px;
    padding: 34px 28px;
    border-right: 0;
    border-bottom: 1px solid var(--line);
  }

  .mode-register .visual-panel {
    border-left: 0;
  }

  .bg-text {
    right: -4%;
    left: auto !important;
    font-size: clamp(130px, 36vw, 220px);
  }

  .mode-register .visual-header,
  .mode-register .visual-footer {
    align-items: flex-start;
    text-align: left;
  }

  .mode-register .hero-desc {
    padding-right: 0;
    padding-left: 18px;
    border-right: 0;
    border-left: 1px solid var(--line);
  }

  .form-container {
    min-height: calc(100vh - 330px);
    padding: 34px 24px;
  }
}

@media (max-width: 640px) {
  .input-grid {
    grid-template-columns: 1fr;
  }

  .visual-header h1 {
    font-size: 46px;
  }

  .footer-info,
  .form-row {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
