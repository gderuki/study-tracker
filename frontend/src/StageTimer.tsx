import { useEffect, useRef, useState } from 'react'
import { notifyBackgroundTab } from './tabAttention'

type Stage = {
  id: number
  type: 'THEORY' | 'PRACTICE' | 'INTERVIEW'
  status: 'ONGOING' | 'PAUSED'
  durationInSeconds: number
  remainingMillis: number
  calculatedAt: string
}

type TimerState =
  | { status: 'loading' }
  | { status: 'error' }
  | { status: 'empty' }
  | { status: 'ready'; stage: Stage; receivedAt: number }

const stageNames = { THEORY: 'Теория', PRACTICE: 'Практика', INTERVIEW: 'Интервью' }

function remainingTime(stage: Stage, receivedAt: number, now: number) {
  const elapsed = stage.status === 'ONGOING' ? Math.max(0, now - receivedAt) : 0
  return Math.max(0, stage.remainingMillis - elapsed)
}

export default function StageTimer({ sessionId, disabled = false }: { sessionId: number; disabled?: boolean }) {
  const [state, setState] = useState<TimerState>({ status: 'loading' })
  const [now, setNow] = useState(() => performance.now())
  const [attempt, setAttempt] = useState(0)
  const [changingStage, setChangingStage] = useState(false)
  const [commandError, setCommandError] = useState<string | null>(null)
  const [soundEnabled, setSoundEnabled] = useState(() => {
    try {
      return localStorage.getItem('stageSoundEnabled') !== 'false'
    } catch {
      return true
    }
  })
  const [soundError, setSoundError] = useState<string | null>(null)
  const chime = useRef<HTMLAudioElement | null>(null)
  const observedStage = useRef<number | null>(null)
  const notifiedStages = useRef(new Set<number>())
  const stopTabAttention = useRef<(() => void) | null>(null)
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
      stopTabAttention.current?.()
    }
  }, [])

  useEffect(() => {
    if (state.status !== 'ready') return
    const { stage, receivedAt } = state
    if (stage.status !== 'ONGOING') return
    if (remainingTime(stage, receivedAt, now) > 0) {
      observedStage.current = stage.id
      return
    }
    if (observedStage.current !== stage.id || notifiedStages.current.has(stage.id)) return
    notifiedStages.current.add(stage.id)
    stopTabAttention.current?.()
    stopTabAttention.current = notifyBackgroundTab(`${stageNames[stage.type]}: время вышло`)
    if (!soundEnabled || !chime.current) return
    chime.current.currentTime = 0
    void chime.current.play().catch(() => {
      setSoundError('Браузер не смог воспроизвести уведомление. Проверь разрешение на автоматическое воспроизведение звука для этого сайта.')
    })
  }, [state, now, soundEnabled])

  function toggleSound(enabled: boolean) {
    setSoundEnabled(enabled)
    setSoundError(null)
    try {
      localStorage.setItem('stageSoundEnabled', String(enabled))
    } catch {
      return
    }
  }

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
  const remaining = remainingTime(stage, receivedAt, now)
  const seconds = Math.ceil(remaining / 1000)
  const formatted = `${Math.floor(seconds / 60).toString().padStart(2, '0')}:${(seconds % 60).toString().padStart(2, '0')}`
  const duration = stage.durationInSeconds * 1000
  const durationLabel = stage.durationInSeconds < 60
    ? `${stage.durationInSeconds} секунд`
    : `${stage.durationInSeconds / 60} минут`
  const progress = Math.min(duration, Math.max(0, duration - remaining))

  return <div className="stage-timer">
    <audio ref={chime} src="/sounds/chime.wav" preload="auto" />
    <p className="stage-label">{stageNames[stage.type]} · {durationLabel}</p>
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
    <div className="stage-actions">
      <label>
        <input type="checkbox" checked={soundEnabled} onChange={event => toggleSound(event.target.checked)} />
        Звук по окончании этапа
      </label>
    </div>
    {soundError && <p role="alert">{soundError}</p>}
    {commandError && <p role="alert">{commandError}</p>}
  </div>
}
