export function rigaDate(date: Date) {
  return new Intl.DateTimeFormat('en-CA', {
    timeZone: 'Europe/Riga', year: 'numeric', month: '2-digit', day: '2-digit',
  }).format(date)
}

export function preparationCalendar(now: Date) {
  const today = new Date(`${rigaDate(now)}T00:00:00Z`)
  const monday = new Date(today)
  monday.setUTCDate(today.getUTCDate() - (today.getUTCDay() + 6) % 7)
  return {
    weekStart: monday.toISOString().slice(0, 10),
    daysLeft: Math.max(0, Math.ceil((Date.UTC(2027, 0, 29) - today.getTime()) / 86400000)),
    examReached: today.getTime() >= Date.UTC(2027, 0, 29),
  }
}

type HistoryEntry = { topicId: number; endTime: string | null; activeMillis: number | null }
type HistoryPage = { content: HistoryEntry[]; hasNext: boolean }

export async function loadWeeklyProgress(topicIds: Set<number>, signal: AbortSignal) {
  const now = new Date()
  const { weekStart } = preparationCalendar(now)
  const total = { sessions: 0, millis: 0, incomplete: 0, undated: 0 }
  let page = 0
  let hasNext = true
  while (hasNext) {
    const response = await fetch(`/api/sessions/history?page=${page}`, { signal })
    if (!response.ok) throw new Error('Could not load weekly progress')
    const history: HistoryPage = await response.json()
    for (const session of history.content) {
      if (!topicIds.has(session.topicId)) continue
      if (!session.endTime) { total.undated++; continue }
      const end = new Date(session.endTime)
      if (rigaDate(end) < weekStart || end > now) continue
      total.sessions++
      if (session.activeMillis === null) total.incomplete++
      else total.millis += session.activeMillis
    }
    // Undated legacy records can be on later pages, so include every page.
    hasNext = history.hasNext && history.content.length > 0
    page++
  }
  return total
}
