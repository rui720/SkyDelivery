const CONFIG = {
  BASE_URL: 'http://localhost:8080',
  WS_URL: 'ws://localhost:8080',
  AI_SERVICE_URL: 'http://localhost:8000',
  SKIP_PAYMENT: true,
  PAYMENT_SKIP_REASON: '测试模式-免支付',
  WS_RECONNECT_MAX: 10,
  WS_RECONNECT_INTERVAL: 3000
}

module.exports = CONFIG
