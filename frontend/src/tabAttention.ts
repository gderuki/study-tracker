export function notifyBackgroundTab(message: string) {
  if (document.visibilityState === 'visible' && document.hasFocus()) return () => {}

  const originalTitle = document.title
  const notificationTitle = `⏰ ${message} — Study Tracker`
  document.title = notificationTitle
  const interval = window.setInterval(() => {
    document.title = document.title === notificationTitle ? originalTitle : notificationTitle
  }, 1000)

  function stop() {
    window.clearInterval(interval)
    document.title = originalTitle
    document.removeEventListener('visibilitychange', onVisibilityChange)
    window.removeEventListener('focus', stop)
  }

  function onVisibilityChange() {
    if (document.visibilityState === 'visible') stop()
  }

  document.addEventListener('visibilitychange', onVisibilityChange)
  window.addEventListener('focus', stop)
  return stop
}
