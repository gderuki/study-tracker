import { useEffect, useState } from 'react'
import { formatDuration } from './formatDuration'
import { loadWeeklyProgress, preparationCalendar } from './progressMetrics'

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
  const [weekly, setWeekly] = useState<Awaited<ReturnType<typeof loadWeeklyProgress>> | null>(null)
  const [weeklyError, setWeeklyError] = useState(false)
  const [calendar, setCalendar] = useState(() => preparationCalendar(new Date()))

  useEffect(() => {
    const controller = new AbortController()
    let requestNumber = 0
    async function load() {
      const request = ++requestNumber
      try {
        const response = await fetch(`/api/statistics/topics?includeTestTopics=${includeTestTopics}`, { signal: controller.signal })
        if (!response.ok) throw new Error('Could not load statistics')
        const topics: TopicStatistics[] = await response.json()
        if (controller.signal.aborted || request !== requestNumber) return
        setState({ status: 'ready', topics })
        setCalendar(preparationCalendar(new Date()))
        setWeekly(null)
        setWeeklyError(false)
        try {
          const progress = await loadWeeklyProgress(new Set(topics.map(topic => topic.topicId)), controller.signal)
          if (!controller.signal.aborted && request === requestNumber) setWeekly(progress)
        } catch {
          if (!controller.signal.aborted && request === requestNumber) setWeeklyError(true)
        }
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
    theory: total.theory + topic.theoryMillis,
    practice: total.practice + topic.practiceMillis,
    interview: total.interview + topic.interviewMillis,
  }), { completed: 0, incomplete: 0, millis: 0, theory: 0, practice: 0, interview: 0 }) : null
  const covered = state.status === 'ready' ? state.topics.filter(topic => topic.completedSessions > 0).length : 0

  return <section id="statistics" className="history preparation" aria-labelledby="statistics-heading">
    <div className="session-heading">
      <div><p className="eyebrow">Каждое занятие — шаг вперёд</p><h2 id="statistics-heading">Твоя подготовка в цифрах</h2></div>
      <button onClick={reload} disabled={state.status === 'loading'}>Обновить статистику</button>
    </div>
    <p className="summary">Даже короткое занятие пополняет твой результат. Здесь виден весь пройденный путь.</p>
    <label className="statistics-filter">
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
      <div className="progress-hero">
        <div><p className="progress-kicker">Твой накопленный результат</p>
          <p className="progress-time">{recordedTime(totals.millis, totals.completed, totals.incomplete)}</p>
          <p>Активной подготовки · {totals.completed} завершённых занятий</p>
          <a href="#session-heading" className="progress-link">Продолжить подготовку <span aria-hidden="true">↗</span></a>
        </div>
        <div className="exam-countdown"><span>{calendar.examReached ? 'Дата аттестации' : 'Дней до аттестации'}</span>
          <strong>{calendar.examReached ? '29.01' : calendar.daysLeft}</strong><span>29 января 2027</span></div>
      </div>
      <div className="progress-grid">
        <article className="progress-card"><p className="progress-kicker">Охват тем</p>
          <p className="progress-number">{covered}<span> / {state.topics.length}</span></p>
          <progress value={covered} max={Math.max(1, state.topics.length)} aria-label="Темы с завершёнными занятиями" />
          <p className="summary">Темы с завершёнными занятиями. Это охват, а не оценка знаний.</p></article>
        <article className="progress-card"><p className="progress-kicker">На этой неделе</p>
          <p className="progress-number">{weekly ? recordedTime(weekly.millis, weekly.sessions, weekly.incomplete) : weeklyError ? 'Нет данных' : 'Загрузка…'}</p>
          <p className="summary">{weekly ? `${weekly.sessions} завершённых занятий` : weeklyError ? 'Не удалось загрузить итог. Нажми «Обновить статистику».' : 'Считаем твои занятия…'}</p>
          <p className="statistics-footnote">С понедельника · время Риги</p>
          {weekly && (weekly.incomplete > 0 || weekly.undated > 0) && <p className="statistics-footnote">Без точного времени: {weekly.incomplete}. Записей без даты, исключённых из недели: {weekly.undated}.</p>}
        </article>
        <article className="progress-card"><p className="progress-kicker">Баланс подготовки</p>
          <div className="stage-distribution" aria-hidden="true">{[
            ['theory', totals.theory], ['practice', totals.practice], ['interview', totals.interview],
          ].map(([name, millis]) => <span key={name} className={`distribution-${name}`} style={{ flexGrow: Number(millis) }} />)}</div>
          <ul className="stage-legend">{[
            ['Теория', totals.theory, 'theory'], ['Практика', totals.practice, 'practice'], ['Интервью', totals.interview, 'interview'],
          ].map(([label, millis, name]) => <li key={label}><span><i className={`distribution-${name}`} />{label}</span><strong>{recordedTime(Number(millis), totals.completed, totals.incomplete)}</strong></li>)}</ul>
        </article>
      </div>
      <p className="statistics-footnote">Учтены только завершённые занятия, без пауз и ожидания между этапами. {totals.incomplete > 0 ? `Без точного времени: ${totals.incomplete} — их время не включено в итог.` : 'Время всех завершённых занятий известно.'}</p>
      {totals.completed === 0 && <p>Завершённых занятий пока нет. Статистика появится после первого занятия.</p>}
      {state.topics.length > 0 && <div className="statistics-table" role="region" aria-label="Таблица статистики" tabIndex={0}>
        <table>
          <caption>Твои темы <span>Активное время по этапам · сначала самые изучаемые</span></caption>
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
