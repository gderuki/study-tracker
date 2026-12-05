import { useEffect, useState } from 'react'

export type ChecklistItem = { id: number; topicId: number; parentId: number | null; title: string; optional: boolean; completed: boolean }
export type Topic = { id: number; title: string; category: string }
export function taskText(title: string) {
  const colon = title.indexOf(':')
  return colon < 0 ? { title, description: '' } : { title: title.slice(0, colon), description: title.slice(colon + 1).trim() }
}
export default function useChecklist() {
  const [items, setItems] = useState<ChecklistItem[]>([])
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(false)
  const [saveError, setSaveError] = useState(false)
  const [saving, setSaving] = useState<number | null>(null)
  const [attempt, setAttempt] = useState(0)
  useEffect(() => {
    const controller = new AbortController()
    async function load() {
      try {
        const response = await fetch('/api/checklist', { signal: controller.signal })
        if (!response.ok) throw new Error('Checklist unavailable')
        const data: ChecklistItem[] = await response.json()
        if (!controller.signal.aborted) { setItems(data); setError(false); setLoading(false) }
      } catch {
        if (!controller.signal.aborted) { setError(true); setLoading(false) }
      }
    }
    void load()
    return () => controller.abort()
  }, [attempt])
  function reload() { setLoading(true); setSaveError(false); setAttempt(value => value + 1) }
  async function toggle(item: ChecklistItem) {
    if (saving !== null) return
    setSaving(item.id); setSaveError(false)
    try {
      const response = await fetch(`/api/checklist/${item.id}`, {
        method: 'PUT', headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ completed: !item.completed }),
      })
      if (!response.ok) throw new Error('Could not save')
      setItems(current => current.map(value => value.id === item.id ? { ...value, completed: !item.completed } : value))
    } catch { setSaveError(true) }
    finally { setSaving(null) }
  }
  const parents = new Set(items.flatMap(item => item.parentId === null ? [] : [item.parentId]))
  const leaves = items.filter(item => !parents.has(item.id))
  return { items, leaves, parents, loading, error, saveError, saving, reload, toggle }
}
