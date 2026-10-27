import fs from 'node:fs'
import path from 'node:path'

const cdpBase = process.env.CDP_URL || 'http://127.0.0.1:9222'
const appBase = process.env.APP_URL || 'http://127.0.0.1:5173'
const username = process.env.TEST_USERNAME
const password = process.env.TEST_PASSWORD
const orderId = process.env.TEST_ORDER_ID
const outputDir = process.env.OUTPUT_DIR || 'test-artifacts'

if (!username || !password || !orderId) {
  throw new Error('TEST_USERNAME、TEST_PASSWORD、TEST_ORDER_ID 均为必填')
}

const apiBase = process.env.API_URL || 'http://127.0.0.1:8080/api'
const sleep = ms => new Promise(resolve => setTimeout(resolve, ms))
const pages = await fetch(`${cdpBase}/json/list`).then(response => response.json())
const page = pages.find(item => item.type === 'page')

if (!page) {
  throw new Error('没有找到可用的浏览器页面')
}

const socket = new WebSocket(page.webSocketDebuggerUrl)
await new Promise((resolve, reject) => {
  socket.onopen = resolve
  socket.onerror = reject
})

let requestId = 0
const pending = new Map()
const eventWaiters = new Map()

socket.onmessage = event => {
  const message = JSON.parse(event.data)
  if (message.id) {
    const handler = pending.get(message.id)
    if (!handler) return
    pending.delete(message.id)
    if (message.error) handler.reject(new Error(message.error.message))
    else handler.resolve(message.result || {})
    return
  }

  const waiters = eventWaiters.get(message.method)
  if (!waiters?.length) return
  eventWaiters.delete(message.method)
  waiters.forEach(resolve => resolve(message.params || {}))
}

function send(method, params = {}) {
  const id = ++requestId
  return new Promise((resolve, reject) => {
    pending.set(id, { resolve, reject })
    socket.send(JSON.stringify({ id, method, params }))
  })
}

function waitForEvent(method, timeout = 10000) {
  return new Promise((resolve, reject) => {
    const timer = setTimeout(() => reject(new Error(`等待事件超时: ${method}`)), timeout)
    const waiters = eventWaiters.get(method) || []
    waiters.push(params => {
      clearTimeout(timer)
      resolve(params)
    })
    eventWaiters.set(method, waiters)
  })
}

async function navigate(url) {
  const loaded = waitForEvent('Page.loadEventFired')
  await send('Page.navigate', { url })
  await loaded
  await sleep(1000)
}

async function evaluate(expression) {
  const result = await send('Runtime.evaluate', {
    expression,
    awaitPromise: true,
    returnByValue: true
  })
  if (result.exceptionDetails) {
    throw new Error(result.exceptionDetails.text)
  }
  return result.result?.value
}

async function screenshot(name) {
  const result = await send('Page.captureScreenshot', {
    format: 'png',
    captureBeyondViewport: false
  })
  const target = path.resolve(outputDir, name)
  fs.mkdirSync(path.dirname(target), { recursive: true })
  fs.writeFileSync(target, Buffer.from(result.data, 'base64'))
  return target
}

const loginResponse = await fetch(`${apiBase}/auth/login`, {
  method: 'POST',
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify({ username, password })
}).then(response => response.json())

if (loginResponse.code !== 200) {
  throw new Error(`登录失败: ${loginResponse.message}`)
}

await send('Page.enable')
await send('Runtime.enable')
await send('Emulation.setDeviceMetricsOverride', {
  width: 1440,
  height: 960,
  deviceScaleFactor: 1,
  mobile: false
})

await navigate(`${appBase}/login`)
const token = JSON.stringify(loginResponse.data.token)
const userInfo = JSON.stringify(JSON.stringify(loginResponse.data.userInfo))
await evaluate(`localStorage.setItem('token', ${token}); localStorage.setItem('userInfo', ${userInfo});`)
await navigate(`${appBase}/dashboard`)

const dashboardState = await evaluate(`({
  title: document.title,
  path: location.pathname,
  notificationBadge: document.querySelector('.notification-badge')?.innerText?.trim() || '',
  hasBell: Boolean(document.querySelector('.notification-btn')),
  bodyText: document.body.innerText.slice(0, 300)
})`)

await evaluate(`document.querySelector('.notification-btn')?.click()`)
await sleep(800)
const notificationState = await evaluate(`({
  panelVisible: Boolean(document.querySelector('.notification-panel')),
  itemCount: document.querySelectorAll('.notification-item').length,
  panelText: document.querySelector('.notification-panel')?.innerText?.slice(0, 500) || ''
})`)
const dashboardShot = await screenshot('dashboard-notifications.png')

await navigate(`${appBase}/order-detail/${orderId}`)
const detailState = await evaluate(`({
  path: location.pathname,
  timelineCount: document.querySelectorAll('.order-timeline .el-timeline-item').length,
  timelineText: document.querySelector('.order-timeline')?.innerText?.slice(0, 800) || '',
  hasHorizontalOverflow: document.documentElement.scrollWidth > window.innerWidth
})`)
const detailShot = await screenshot('order-detail-logs.png')

await send('Emulation.setDeviceMetricsOverride', {
  width: 390,
  height: 844,
  deviceScaleFactor: 1,
  mobile: true
})
await navigate(`${appBase}/order-detail/${orderId}`)
const mobileState = await evaluate(`({
  width: window.innerWidth,
  scrollWidth: document.documentElement.scrollWidth,
  hasHorizontalOverflow: document.documentElement.scrollWidth > window.innerWidth,
  timelineCount: document.querySelectorAll('.order-timeline .el-timeline-item').length
})`)
const mobileShot = await screenshot('order-detail-mobile.png')

console.log(JSON.stringify({
  dashboardState,
  notificationState,
  detailState,
  mobileState,
  screenshots: [dashboardShot, detailShot, mobileShot]
}, null, 2))

socket.close()
