import { useEffect, useRef, useState } from 'react'
import './App.css'
import StageTimer from './StageTimer'
import SessionHistory from './SessionHistory'
import TopicStatistics from './TopicStatistics'
import StudyChecklist from './StudyChecklist'
import TodayPlan from './TodayPlan'
import useChecklist, { taskText } from './useChecklist'

type StudyTopic = {
  id: number
  title: string
  category: string
  description: string
  niceToHave: boolean
}

type TopicsState =
  | { status: 'loading' }
  | { status: 'success'; topics: StudyTopic[] }
  | { status: 'error' }

type StudySession = {
  id: number
  startTime: string
  endTime: string | null
  status: 'STARTED' | 'COMPLETED' | 'CANCELLED'
  studyTopic: StudyTopic
}

type SessionState =
  | { status: 'loading' }
  | { status: 'success'; session: StudySession | null }
  | { status: 'error' }

const screens = [
  ['today', 'Сегодня'], ['program', 'Программа'], ['progress', 'Прогресс'], ['history', 'История'],
] as const
type Screen = typeof screens[number][0]
function currentScreen(): Screen {
  const hash = window.location.hash.slice(1)
  if (['session-heading', 'session', 'focus'].includes(hash)) return 'today'
  if (['checklist', 'topics'].includes(hash)) return 'program'
  if (hash === 'statistics') return 'progress'
  return screens.find(([id]) => id === hash)?.[0] ?? 'today'
}

async function fetchActiveSession(signal?: AbortSignal): Promise<StudySession | null> {
  const response = await fetch('/api/sessions/active', { signal })
  if (response.status === 204) return null
  if (response.status !== 200) throw new Error('Could not load active session')
  return response.json()
}

function App() {
  const checklist = useChecklist()
  const [screen, setScreen] = useState<Screen>(currentScreen)
  const content = useRef<HTMLElement>(null)
  const screenHeading = useRef<HTMLHeadingElement>(null)
  const [state, setState] = useState<TopicsState>({ status: 'loading' })
  const [attempt, setAttempt] = useState(0)
  const [sessionState, setSessionState] = useState<SessionState>({ status: 'loading' })
  const [sessionAttempt, setSessionAttempt] = useState(0)
  const [startingTopicId, setStartingTopicId] = useState<number | null>(null)
  const [startError, setStartError] = useState<string | null>(null)
  const [completingSession, setCompletingSession] = useState(false)
  const [completionError, setCompletionError] = useState<string | null>(null)
  const [completionMessage, setCompletionMessage] = useState<string | null>(null)

  useEffect(() => {
    function onNavigate() { setScreen(currentScreen()) }
    window.addEventListener('hashchange', onNavigate)
    return () => window.removeEventListener('hashchange', onNavigate)
  }, [])

  useEffect(() => {
    content.current?.scrollTo(0, 0)
    screenHeading.current?.focus({ preventScroll: true })
  }, [screen])

  function navigate(next: Screen) {
    window.location.assign(`#${next}`)
    setScreen(next)
  }

  useEffect(() => {
    if (startingTopicId !== null || completingSession) return
    const controller = new AbortController()
    let requestNumber = 0

    async function loadSession() {
      const request = ++requestNumber
      try {
        const session = await fetchActiveSession(controller.signal)
        if (!controller.signal.aborted && request === requestNumber) {
          setSessionState({ status: 'success', session })
        }
      } catch {
        if (!controller.signal.aborted && request === requestNumber) setSessionState({ status: 'error' })
      }
    }

    function onVisibilityChange() {
      if (document.visibilityState === 'visible') void loadSession()
    }

    function onFocus() {
      void loadSession()
    }

    void loadSession()
    const refresh = window.setInterval(() => {
      if (document.visibilityState === 'visible') void loadSession()
    }, 30000)
    document.addEventListener('visibilitychange', onVisibilityChange)
    window.addEventListener('focus', onFocus)
    return () => {
      controller.abort()
      window.clearInterval(refresh)
      document.removeEventListener('visibilitychange', onVisibilityChange)
      window.removeEventListener('focus', onFocus)
    }
  }, [sessionAttempt, startingTopicId, completingSession])

  function reloadSession() {
    setSessionState({ status: 'loading' })
    setSessionAttempt(value => value + 1)
  }

  async function startSession(topicId: number) {
    if (startingTopicId !== null || completingSession || sessionState.status !== 'success' || sessionState.session) return
    setStartingTopicId(topicId)
    navigate('today')
    setStartError(null)
    setCompletionError(null)
    setCompletionMessage(null)
    try {
      const response = await fetch('/api/sessions', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ topicId }),
      })
      if (response.status === 409) {
        setStartError('Занятие уже запущено. Обновляем его состояние.')
        reloadSession()
        return
      }
      if (response.status === 404) {
        setStartError('Тема больше не существует. Обнови список тем.')
        return
      }
      if (response.status !== 201) throw new Error('Could not start session')
      const session: StudySession = await response.json()
      setSessionState({ status: 'success', session })
    } catch {
      setStartError('Не удалось подтвердить запуск занятия. Проверь состояние перед повторной попыткой.')
      // The server may have saved the session even if its response was lost.
      reloadSession()
    } finally {
      setStartingTopicId(null)
    }
  }

  async function completeSession() {
    if (completingSession || startingTopicId !== null || sessionState.status !== 'success' || !sessionState.session) return
    const sessionId = sessionState.session.id
    setCompletingSession(true)
    setCompletionError(null)
    setCompletionMessage(null)
    setStartError(null)
    try {
      const response = await fetch(`/api/sessions/${sessionId}/complete`, { method: 'POST' })
      if (response.status === 404 || response.status === 409) {
        setCompletionError(response.status === 404
          ? 'Занятие больше не найдено. Обновляем текущее состояние.'
          : 'Состояние занятия уже изменилось. Обновляем текущее состояние.')
        return
      }
      if (response.status !== 200) throw new Error('Could not complete session')
      setCompletionMessage('Занятие завершено.')
    } catch {
      setCompletionError('Не удалось подтвердить завершение занятия. Проверяем его состояние перед повторной попыткой.')
    } finally {
      // Reconcile even when the response is lost: the server may have completed the session.
      reloadSession()
      setCompletingSession(false)
    }
  }

  const activeSession = sessionState.status === 'success' ? sessionState.session : null
  const cannotStart = sessionState.status !== 'success' || activeSession !== null || startingTopicId !== null || completingSession

  useEffect(() => {
    const controller = new AbortController()

    async function loadTopics() {
      try {
        const response = await fetch('/api/topics', { signal: controller.signal })
        if (!response.ok) throw new Error('Could not load topics')
        const topics: StudyTopic[] = await response.json()
        if (!controller.signal.aborted) setState({ status: 'success', topics })
      } catch {
        if (!controller.signal.aborted) setState({ status: 'error' })
      }
    }

    void loadTopics()
    return () => controller.abort()
  }, [attempt])

  function reload() {
    setState({ status: 'loading' })
    setAttempt(value => value + 1)
    reloadSession()
  }

  const currentTask = activeSession ? checklist.leaves.find(item => item.topicId === activeSession.studyTopic.id && !item.completed) : undefined
  const currentTaskText = currentTask ? taskText(currentTask.title) : null

  return <div className="app">
    <header className="topbar">
      <div className="shell-content">
      <a className="brand" href="#today">Study Tracker<span>Подготовка к интервью</span></a>
      <nav className="app-navigation" aria-label="Разделы приложения">
        {screens.map(([id, label]) => <a key={id} href={'#' + id} aria-current={screen === id ? 'page' : undefined}>
          {label}{id === 'today' && activeSession && <span className="live-dot" aria-label="Занятие идёт" />}
        </a>)}
      </nav>
      <span className="assessment">Аттестация · 29 января 2027</span>
      </div>
    </header>
    <main ref={content} className="workspace" id="workspace">
      <div className="shell-content">
      <div className="page-heading"><h1 ref={screenHeading} tabIndex={-1}>{screens.find(([id]) => id === screen)?.[1]}</h1></div>

      <div hidden={screen !== 'today'} className="today-screen">
        {sessionState.status === 'loading' && <p role="status">Проверяем текущее занятие…</p>}
        {sessionState.status === 'error' && <div className="notice" role="alert"><p>Не удалось загрузить занятие.</p>
          <button onClick={reloadSession} disabled={startingTopicId !== null || completingSession}>Повторить</button></div>}
        {sessionState.status === 'success' && !activeSession && state.status === 'success' && <TodayPlan topics={state.topics}
          checklist={checklist} onStart={id => void startSession(id)} disabled={cannotStart} onProgram={() => navigate('program')} />}
        {activeSession && <section className="session-panel notice" aria-labelledby="session-heading" aria-busy={completingSession}>
          <p className="eyebrow">Текущее занятие</p>
          <h2 id="session-heading">{activeSession.studyTopic.title}</h2>
          {currentTask && currentTaskText && <details className="active-task"><summary>Задание: {currentTaskText.title}</summary>
            <p>{currentTaskText.description || currentTaskText.title}</p>
            <a href="#program">Отметить изученное в программе ↗</a></details>}
          {checklist.saveError && <div role="alert"><p>Не удалось подтвердить отметку.</p><button onClick={checklist.reload}>Проверить отметки</button></div>}
          <StageTimer key={activeSession.id + '-' + sessionAttempt} sessionId={activeSession.id} disabled={completingSession} />
          <button className="quiet-button" onClick={() => void completeSession()} disabled={completingSession || startingTopicId !== null}>
            {completingSession ? 'Завершаем…' : 'Завершить занятие'}
          </button>
        </section>}
        {startError && <p className="start-error" role="alert">{startError}</p>}
        {completionError && <p className="start-error" role="alert">{completionError}</p>}
        {completionMessage && <p className="completion-message" role="status">{completionMessage}</p>}
      </div>

      {(screen === 'program' || (screen === 'today' && !activeSession)) && state.status === 'loading' && <p role="status">Загружаем темы…</p>}
      {(screen === 'program' || (screen === 'today' && !activeSession)) && state.status === 'error' && <div className="notice" role="alert">
        <p>Не удалось загрузить темы.</p><button onClick={reload}>Повторить</button></div>}
      {screen === 'program' && state.status === 'success' && <StudyChecklist topics={state.topics} checklist={checklist}
        onStart={id => void startSession(id)} cannotStart={cannotStart} />}
      {screen === 'progress' && <TopicStatistics refreshKey={sessionAttempt} checklist={checklist} topics={state.status === 'success' ? state.topics : []} />}
      {screen === 'history' && <SessionHistory refreshKey={sessionAttempt} />}
      </div>
    </main>
    <footer><div className="shell-content"><span>Java Core · Streams · Messaging</span>{activeSession
      ? <a href="#today">Вернуться к занятию ↗</a>
      : <span>29 января 2027</span>}</div></footer>
  </div>
}

export default App
