import { useEffect, useState } from 'react'
import { formatDuration } from './formatDuration'

type TopicStatistics = {
  topicId: number
  topicTitle: string
  testTopic: boolean
  completedSessions: number
  incompleteSessions: number
  activeMillis: number
  theoryMillis: number
  practiceMillis: number
  interviewMillis: number
}

type StatisticsState =
  | { status: 'loading' }
  | { status: 'error' }
  | { status: 'ready'; topics: TopicStatistics[] }

function recordedTime(millis: number, completed: number, incomplete: number) {
  return formatDuration(completed > 0 && completed === incomplete ? null : millis)
}

export default function TopicStatistics({ refreshKey }: { refreshKey: number }) {
  const [state, setState] = useState<StatisticsState>({ status: 'loading' })
  const [includeTestTopics, setIncludeTestTopics] = useState(false)
  const [attempt, setAttempt] = useState(0)

  useEffect(() => {
    const controller = new AbortController()
    let requestNumber = 0
    async function load() {
      const request = ++requestNumber
      try {
        const response = await fetch(`/api/statistics/topics?includeTestTopics=${includeTestTopics}`, { signal: controller.signal })
        if (!response.ok) throw new Error('Could not load statistics')
        const topics: TopicStatistics[] = await response.json()
        if (!controller.signal.aborted && request === requestNumber) setState({ status: 'ready', topics })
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
  }, [includeTestTopics, attempt, refreshKey])

  function reload() {
    setState({ status: 'loading' })
    setAttempt(value => value + 1)
  }

  const totals = state.status === 'ready' ? state.topics.reduce((total, topic) => ({
    completed: total.completed + topic.completedSessions,
    incomplete: total.incomplete + topic.incompleteSessions,
    millis: total.millis + topic.activeMillis,
  }), { completed: 0, incomplete: 0, millis: 0 }) : null

  return <section id="statistics" className="history" aria-labelledby="statistics-heading">
    <div className="session-heading">
      <h2 id="statistics-heading">Статистика по темам</h2>
      <button onClick={reload} disabled={state.status === 'loading'}>Обновить статистику</button>
    </div>
    <p className="summary">Только завершённые занятия, без пауз и ожидания между этапами. Время занятий с неполными данными не включено.</p>
    <label>
      <input type="checkbox" checked={includeTestTopics} onChange={event => {
        setState({ status: 'loading' })
        setIncludeTestTopics(event.target.checked)
      }} />
      Учитывать тестовые темы
    </label>
    {state.status === 'loading' && <p role="status">Загружаем статистику…</p>}
    {state.status === 'error' && <div role="alert">
      <p>Не удалось загрузить статистику.</p>
      <button onClick={reload}>Повторить загрузку статистики</button>
    </div>}
    {state.status === 'ready' && totals && <>
      <div className="statistics-totals">
        <p>Завершено занятий: <strong>{totals.completed}</strong></p>
        <p>Учтённое активное время: <strong>{recordedTime(totals.millis, totals.completed, totals.incomplete)}</strong></p>
        <p>Занятий без точного времени: <strong>{totals.incomplete}</strong></p>
      </div>
      {totals.completed === 0 && <p>Завершённых занятий пока нет. Статистика появится после первого занятия.</p>}
      {state.topics.length > 0 && <div className="statistics-table" role="region" aria-label="Таблица статистики" tabIndex={0}>
        <table>
          <caption>Активное время по темам и этапам</caption>
          <thead><tr>
            <th scope="col">Тема</th><th scope="col">Занятия</th><th scope="col">Без точного времени</th>
            <th scope="col">Всего</th><th scope="col">Теория</th><th scope="col">Практика</th><th scope="col">Интервью</th>
          </tr></thead>
          <tbody>{state.topics.map(topic => <tr key={topic.topicId}>
            <th scope="row">{topic.topicTitle}{topic.testTopic && <span className="badge optional">Тестовая</span>}</th>
            <td>{topic.completedSessions}</td><td>{topic.incompleteSessions}</td>
            {[topic.activeMillis, topic.theoryMillis, topic.practiceMillis, topic.interviewMillis].map((millis, index) =>
              <td key={index}>{recordedTime(millis, topic.completedSessions, topic.incompleteSessions)}</td>)}
          </tr>)}</tbody>
        </table>
      </div>}
    </>}
  </section>
}
