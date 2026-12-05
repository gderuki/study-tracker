import { useState } from 'react'
import type useChecklist from './useChecklist'
import { taskText, type ChecklistItem, type Topic } from './useChecklist'

export default function StudyChecklist({ topics, onStart, cannotStart, checklist }: {
  topics: Topic[]; onStart: (id: number) => void; cannotStart: boolean; checklist: ReturnType<typeof useChecklist>
}) {
  const [mode, setMode] = useState('focus')
  const [search, setSearch] = useState('')
  const [filter, setFilter] = useState('all')
  const [selectedCategory, setSelectedCategory] = useState('')
  const { items, leaves, parents, loading, error, saveError, saving, reload, toggle } = checklist
  const focusOnly = mode === 'focus'
  const programTopics = topics.filter(topic => (topic.category === 'Interview Focus') === focusOnly)
  const programIds = new Set(programTopics.map(topic => topic.id))
  const programLeaves = leaves.filter(item => programIds.has(item.topicId))
  const completed = programLeaves.filter(item => item.completed).length
  const children = (id: number | null, topicId: number) => items.filter(item => item.parentId === id && item.topicId === topicId)
  function descendants(item: ChecklistItem): ChecklistItem[] {
    const nested = children(item.id, item.topicId)
    return nested.length ? nested.flatMap(descendants) : [item]
  }
  const query = search.trim().toLocaleLowerCase()
  function matches(item: ChecklistItem, ancestorMatches = false): boolean {
    const topic = topics.find(topic => topic.id === item.topicId)
    const textMatch = ancestorMatches || !query || `${topic?.title} ${topic?.category} ${item.title}`.toLocaleLowerCase().includes(query)
    const statusMatch = filter === 'all' || (filter === 'mandatory' ? !item.optional : descendants(item).some(leaf => !leaf.completed))
    return (textMatch && statusMatch) || children(item.id, item.topicId).some(child => matches(child, textMatch))
  }
  function renderItems(parentId: number | null, topicId: number, ancestorMatches = false) {
    return <ul className="checklist-items">{children(parentId, topicId).filter(item => matches(item, ancestorMatches)).map(item => {
      const nested = parents.has(item.id)
      const branch = descendants(item)
      const text = focusOnly ? taskText(item.title) : { title: item.title, description: '' }
      const textMatch = ancestorMatches || (!!query && item.title.toLocaleLowerCase().includes(query))
      return <li key={item.id}>
        <div className="checklist-row">
          {nested ? <span className="checklist-parent">{item.title} <small>{branch.filter(leaf => leaf.completed).length}/{branch.length}</small></span>
            : text.description ? <div className="task-row task-with-details"><input type="checkbox" aria-label={text.title} checked={item.completed}
              disabled={saving !== null || saveError} onChange={() => void toggle(item)} />
              <details className="task-details"><summary className={item.completed ? 'checklist-done' : ''}>{text.title}</summary><p>{text.description}</p>
                <p className="task-criterion">Готово, когда можешь показать результат и объяснить решение без подсказок.</p></details></div>
              : <label><input type="checkbox" checked={item.completed} disabled={saving !== null || saveError}
                onChange={() => void toggle(item)} /><span className={item.completed ? 'checklist-done' : ''}>{text.title}</span></label>}
          {!focusOnly && <span className={item.optional ? 'badge optional' : 'badge'}>{item.optional ? 'N' : 'M'}</span>}
        </div>
        {nested && renderItems(item.id, topicId, textMatch)}
      </li>
    })}</ul>
  }
  const categories = [...new Set(programTopics.map(topic => topic.category))]
  const activeCategory = categories.includes(selectedCategory) ? selectedCategory : categories[0]
  const visibleTopics = programTopics.filter(topic =>
    (focusOnly || query || topic.category === activeCategory) &&
    (children(null, topic.id).some(item => matches(item)) || (!items.some(item => item.topicId === topic.id) && filter === 'all' &&
      (!query || `${topic.title} ${topic.category}`.toLocaleLowerCase().includes(query)))))

  return <section className="program" aria-label="Учебная программа">
    <div className="program-toolbar">
      <div className="segmented-control" aria-label="Программа подготовки">
        <button aria-pressed={focusOnly} onClick={() => { setMode('focus'); setSelectedCategory(''); setSearch(''); setFilter('all') }}>Мои приоритеты</button>
        <button aria-pressed={!focusOnly} onClick={() => { setMode('all'); setSelectedCategory(''); setSearch(''); setFilter('all') }}>Весь чеклист</button>
      </div>
      {!loading && !error && <span className="program-count">{completed} / {programLeaves.length} изучено</span>}
    </div>
    {loading ? <p role="status">Загружаем программу…</p> : error ? <div role="alert"><p>Не удалось загрузить программу.</p><button onClick={reload}>Повторить</button></div> : <>
      <div className="checklist-filters"><label>Поиск<input type="search" value={search} onChange={event => setSearch(event.target.value)} placeholder="Тема или навык" /></label>
        <label>Показать<select value={filter} onChange={event => setFilter(event.target.value)}>
          <option value="all">Все пункты</option>{!focusOnly && <option value="mandatory">Обязательные</option>}<option value="remaining">Ещё не изучено</option>
        </select></label></div>
      {saveError && <div role="alert" className="start-error"><p>Не удалось подтвердить сохранение.</p><button onClick={reload}>Проверить отметки</button></div>}
      <span className="save-status" role="status">{saving !== null ? 'Сохраняем…' : ''}</span>
      {!focusOnly && !query && <div className="category-navigation" aria-label="Разделы чеклиста">{categories.map(category =>
        <button key={category} aria-pressed={activeCategory === category} onClick={() => setSelectedCategory(category)}>{category}</button>)}</div>}
      {!focusOnly && <p className="statistics-footnote">M — обязательное · N — дополнительное</p>}
      {visibleTopics.length === 0 && <p className="empty-message">По этому фильтру пунктов нет.</p>}
      {visibleTopics.map(topic => {
        const topicLeaves = leaves.filter(item => item.topicId === topic.id)
        return <details key={`${topic.id}-${query}-${filter}`} className="checklist-topic" open={query || filter !== 'all' ? true : undefined}>
          <summary>{topic.title}{topicLeaves.length > 0 && <span>{topicLeaves.filter(item => item.completed).length}/{topicLeaves.length}</span>}</summary>
          <div className="topic-study-action"><button className="primary-button" disabled={cannotStart} onClick={() => onStart(topic.id)}>Начать занятие</button></div>
          {renderItems(null, topic.id)}
        </details>
      })}
    </>}
  </section>
}
