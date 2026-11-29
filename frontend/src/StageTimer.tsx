import { useEffect, useRef, useState } from 'react'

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

export default function StageTimer({ sessionId, disabled = false }: { sessionId: number; disabled?: boolean }) {
  const [state, setState] = useState<TimerState>({ status: 'loading' })
  const [now, setNow] = useState(() => performance.now())
  const [attempt, setAttempt] = useState(0)
  const [changingStage, setChangingStage] = useState(false)
  const [commandError, setCommandError] = useState<string | null>(null)
  const requestNumber = useRef(0)
  const commandController = useRef<AbortController | null>(null)

  useEffect(() => {
    const controller = new AbortController()

    async function load() {
      if (commandController.current) return
      const request = ++requestNumber.current
      try {
        const response = await fetch(`/api/sessions/${sessionId}/stage`, { signal: controller.signal })
        if (response.status === 204) {
          if (!controller.signal.aborted && request === requestNumber.current) setState({ status: 'empty' })
          return
        }
        if (response.status !== 200) throw new Error('Could not load stage')
        const stage: Stage = await response.json()
        if (!controller.signal.aborted && request === requestNumber.current) {
          const receivedAt = performance.now()
          setNow(receivedAt)
          setState({ status: 'ready', stage, receivedAt })
        }
      } catch {
        if (!controller.signal.aborted && request === requestNumber.current) setState({ status: 'error' })
      }
    }

    function onVisibilityChange() {
      if (document.visibilityState === 'visible') void load()
    }

    function onFocus() {
      void load()
    }

    void load()
    const refresh = window.setInterval(() => void load(), 30000)
    document.addEventListener('visibilitychange', onVisibilityChange)
    window.addEventListener('focus', onFocus)
    return () => {
      controller.abort()
      window.clearInterval(refresh)
      document.removeEventListener('visibilitychange', onVisibilityChange)
      window.removeEventListener('focus', onFocus)
    }
  }, [sessionId, attempt])

  useEffect(() => {
    const tick = window.setInterval(() => setNow(performance.now()), 250)
    return () => {
      window.clearInterval(tick)
      commandController.current?.abort()
    }
  }, [])

  async function changeStage(action: 'pause' | 'resume' | 'next') {
    if (disabled || commandController.current || state.status !== 'ready') return
    const controller = new AbortController()
    commandController.current = controller
    ++requestNumber.current
    setChangingStage(true)
    setCommandError(null)
    try {
      const response = await fetch(`/api/sessions/${sessionId}/stage/${action}?stageId=${state.stage.id}`, {
        method: 'POST', signal: controller.signal,
      })
      if (response.status === 404 || response.status === 409) {
        if (controller.signal.aborted) return
        setCommandError('Состояние занятия уже изменилось. Обновляем таймер.')
        setState({ status: 'loading' })
        return
      }
      if (response.status !== 200) throw new Error('Could not change stage')
      const stage: Stage = await response.json()
      if (!controller.signal.aborted) {
        const receivedAt = performance.now()
        setNow(receivedAt)
        setState({ status: 'ready', stage, receivedAt })
      }
    } catch {
      if (!controller.signal.aborted) {
        setCommandError('Не удалось подтвердить изменение. Проверяем состояние таймера.')
        setState({ status: 'loading' })
      }
    } finally {
      if (!controller.signal.aborted) {
        commandController.current = null
        setChangingStage(false)
        setAttempt(value => value + 1)
      }
    }
  }

  if (state.status === 'loading') return <p role="status">Загружаем таймер…</p>
  if (state.status === 'empty') return <div>
    <p>Для этого занятия нет текущего этапа. Таймер появится при запуске нового занятия.</p>
    {commandError && <p role="alert">{commandError}</p>}
  </div>
  if (state.status === 'error') return <div role="alert">
    <p>Не удалось обновить таймер.</p>
    {commandError && <p>{commandError}</p>}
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
      ? stage.type === 'INTERVIEW' ? 'Интервью окончено. Можно завершить занятие.' : 'Время этапа истекло. Следующий этап начнётся после нажатия кнопки.'
      : stage.status === 'PAUSED' ? 'Таймер на паузе' : 'Время идёт, даже если закрыть страницу.'}</p>
    <div className="stage-actions">
    {remaining > 0 && <button disabled={disabled || changingStage}
      onClick={() => void changeStage(stage.status === 'PAUSED' ? 'resume' : 'pause')}>
      {changingStage ? 'Сохраняем…' : stage.status === 'PAUSED' ? 'Продолжить' : 'Пауза'}
    </button>}
    {stage.type !== 'INTERVIEW' && <button disabled={disabled || changingStage}
      onClick={() => void changeStage('next')}>
      {changingStage ? 'Сохраняем…' : stage.type === 'THEORY' ? 'Перейти к практике' : 'Перейти к интервью'}
    </button>}
    </div>
    {stage.type !== 'INTERVIEW' && remaining > 0 && <p>Переход завершит текущий этап досрочно.</p>}
    {commandError && <p role="alert">{commandError}</p>}
  </div>
}
