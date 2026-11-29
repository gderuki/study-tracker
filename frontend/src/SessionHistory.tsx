import { useEffect, useState } from 'react'

type HistoryStage = {
  type: 'THEORY' | 'PRACTICE' | 'INTERVIEW'
  durationInSeconds: number
  activeMillis: number | null
}

type HistorySession = {
  id: number
  topicTitle: string
  startTime: string
  endTime: string | null
  activeMillis: number | null
  stages: HistoryStage[]
}

type HistoryPage = { content: HistorySession[]; page: number; hasNext: boolean }
type HistoryState =
  | { status: 'loading' }
  | { status: 'error' }
  | { status: 'ready'; data: HistoryPage }

const stageNames = { THEORY: 'Теория', PRACTICE: 'Практика', INTERVIEW: 'Интервью' }

function formatDuration(millis: number | null) {
  if (millis === null) return 'Нет данных'
  if (millis > 0 && millis < 1000) return 'Меньше секунды'
  const seconds = Math.floor(millis / 1000)
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor(seconds % 3600 / 60)
  return `${hours > 0 ? `${hours} ч ` : ''}${minutes} мин ${seconds % 60} сек`
}

export default function SessionHistory({ refreshKey }: { refreshKey: number }) {
  const [state, setState] = useState<HistoryState>({ status: 'loading' })
  const [page, setPage] = useState(0)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    let requestNumber = 0
    async function load() {
      const request = ++requestNumber
      try {
        const response = await fetch(`/api/sessions/history?page=${page}`, { signal: controller.signal })
        if (!response.ok) throw new Error('Could not load history')
        const data: HistoryPage = await response.json()
        if (!controller.signal.aborted && request === requestNumber) setState({ status: 'ready', data })
      } catch {
        if (!controller.signal.aborted && request === requestNumber) setState({ status: 'error' })
      }
    }
    function onFocus() {
      if (document.visibilityState === 'visible') void load()
    }
    void load()
    const interval = window.setInterval(onFocus, 30000)
    window.addEventListener('focus', onFocus)
    document.addEventListener('visibilitychange', onFocus)
    return () => {
      controller.abort()
      window.clearInterval(interval)
      window.removeEventListener('focus', onFocus)
      document.removeEventListener('visibilitychange', onFocus)
    }
  }, [page, attempt, refreshKey])

  function reload() {
    setState({ status: 'loading' })
    setPage(0)
    setAttempt(value => value + 1)
  }

  function changePage(nextPage: number) {
    setState({ status: 'loading' })
    setPage(nextPage)
  }

  return <section id="history" className="history" aria-labelledby="history-heading">
    <div className="session-heading">
      <h2 id="history-heading">История занятий</h2>
      <button onClick={reload} disabled={state.status === 'loading'}>Обновить историю</button>
    </div>
    <p className="summary">Завершённые занятия. Активное время не включает паузы и ожидание после истечения этапа.</p>
    {state.status === 'loading' && <p role="status">Загружаем историю…</p>}
    {state.status === 'error' && <div role="alert">
      <p>Не удалось загрузить историю занятий.</p>
      <button onClick={reload}>Повторить загрузку истории</button>
    </div>}
    {state.status === 'ready' && <>
      {state.data.content.length === 0 && <p>Завершённых занятий пока нет.</p>}
      <ol className="history-list">
        {state.data.content.map(session => <li key={session.id}>
          <article className="history-session">
            <h3>{session.topicTitle}</h3>
            <p>Начало: <time dateTime={session.startTime}>{new Date(session.startTime).toLocaleString('ru-RU')}</time></p>
            <p>Завершение: {session.endTime
              ? <time dateTime={session.endTime}>{new Date(session.endTime).toLocaleString('ru-RU')}</time>
              : 'Нет данных'}</p>
            <p className="history-duration">Активное время: {formatDuration(session.activeMillis)}</p>
            {session.activeMillis === null && <p className="summary">В старой записи недостаточно данных для точного расчёта времени.</p>}
            {session.stages.length > 0 && <details>
              <summary>Этапы занятия</summary>
              <ul className="history-stages">
                {session.stages.map(stage => <li key={stage.type}>
                  <span>{stageNames[stage.type]}</span>
                  <span>{formatDuration(stage.activeMillis)}</span>
                </li>)}
              </ul>
            </details>}
          </article>
        </li>)}
      </ol>
      {(state.data.page > 0 || state.data.hasNext) && <nav className="stage-actions" aria-label="Страницы истории">
        <button disabled={state.data.page === 0} onClick={() => changePage(state.data.page - 1)}>Назад</button>
        <span>Страница {state.data.page + 1}</span>
        <button disabled={!state.data.hasNext} onClick={() => changePage(state.data.page + 1)}>Далее</button>
      </nav>}
    </>}
  </section>
}
