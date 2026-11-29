import { useEffect, useState } from 'react'

type Stage = {
  id: number
  type: 'THEORY' | 'PRACTICE' | 'INTERVIEW'
  status: 'ONGOING' | 'PAUSED'
  durationInMinutes: number
  remainingMillis: number
  calculatedAt: string
}

type TimerState =
  | { status: 'loading' }
  | { status: 'error' }
  | { status: 'empty' }
  | { status: 'ready'; stage: Stage; receivedAt: number }

const stageNames = { THEORY: 'Теория', PRACTICE: 'Практика', INTERVIEW: 'Интервью' }

export default function StageTimer({ sessionId }: { sessionId: number }) {
  const [state, setState] = useState<TimerState>({ status: 'loading' })
  const [now, setNow] = useState(() => performance.now())
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    let requestNumber = 0

    async function load() {
      const request = ++requestNumber
      try {
        const response = await fetch(`/api/sessions/${sessionId}/stage`, { signal: controller.signal })
        if (response.status === 204) {
          if (!controller.signal.aborted && request === requestNumber) setState({ status: 'empty' })
          return
        }
        if (response.status !== 200) throw new Error('Could not load stage')
        const stage: Stage = await response.json()
        if (!controller.signal.aborted && request === requestNumber) {
          const receivedAt = performance.now()
          setNow(receivedAt)
          setState({ status: 'ready', stage, receivedAt })
        }
      } catch {
        if (!controller.signal.aborted && request === requestNumber) setState({ status: 'error' })
      }
    }

    function onVisibilityChange() {
      if (document.visibilityState === 'visible') void load()
    }

    void load()
    const refresh = window.setInterval(() => void load(), 30000)
    document.addEventListener('visibilitychange', onVisibilityChange)
    return () => {
      controller.abort()
      window.clearInterval(refresh)
      document.removeEventListener('visibilitychange', onVisibilityChange)
    }
  }, [sessionId, attempt])

  useEffect(() => {
    const tick = window.setInterval(() => setNow(performance.now()), 250)
    return () => window.clearInterval(tick)
  }, [])

  if (state.status === 'loading') return <p role="status">Загружаем таймер…</p>
  if (state.status === 'empty') return <p>Для этого занятия нет текущего этапа. Таймер появится при запуске нового занятия.</p>
  if (state.status === 'error') return <div role="alert">
    <p>Не удалось обновить таймер.</p>
    <button onClick={() => setAttempt(value => value + 1)}>Повторить загрузку таймера</button>
  </div>

  const { stage, receivedAt } = state
  const elapsed = stage.status === 'ONGOING' ? Math.max(0, now - receivedAt) : 0
  const remaining = Math.max(0, stage.remainingMillis - elapsed)
  const seconds = Math.ceil(remaining / 1000)
  const formatted = `${Math.floor(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}`
  const duration = stage.durationInMinutes * 60000
  const progress = Math.min(duration, Math.max(0, duration - remaining))

  return <div className="stage-timer">
    <p className="stage-label">{stageNames[stage.type]} · {stage.durationInMinutes} минут</p>
    <div className="timer-value" role="timer" aria-live="off" aria-label="Осталось времени">{formatted}</div>
    <progress max={duration} value={progress} aria-label="Прогресс этапа" />
    <p role="status">{remaining === 0
      ? 'Время этапа истекло. Можно завершить занятие.'
      : stage.status === 'PAUSED' ? 'Таймер на паузе' : 'Время идёт, даже если закрыть страницу.'}</p>
  </div>
}
