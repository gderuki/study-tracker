import type useChecklist from './useChecklist'
import { taskText, type Topic } from './useChecklist'

export default function TodayPlan({ topics, checklist, onStart, disabled, onProgram }: {
  topics: Topic[]; checklist: ReturnType<typeof useChecklist>; onStart: (id: number) => void; disabled: boolean; onProgram: () => void
}) {
  const { leaves, loading, error, reload } = checklist
  const focusTopics = topics.filter(topic => topic.category === 'Interview Focus')
  const focusIds = new Set(focusTopics.map(topic => topic.id))
  const focusLeaves = leaves.filter(item => focusIds.has(item.topicId))
  const next = focusLeaves.find(item => !item.completed)
  const topic = focusTopics.find(topic => topic.id === next?.topicId)
  const text = next ? taskText(next.title) : null

  if (loading) return <p role="status">Подбираем следующее задание…</p>
  if (error) return <div className="notice" role="alert"><p>Не удалось загрузить план подготовки.</p><button onClick={reload}>Повторить</button></div>
  return <section className="today-plan" aria-labelledby="next-task-heading">
    <p className="eyebrow">{topic ? `Следующий шаг · ${topic.title}` : 'Твой следующий шаг'}</p>
    <h2 id="next-task-heading">{text?.title ?? (focusLeaves.length ? 'Приоритетный трек пройден' : 'Выбери тему для подготовки')}</h2>
    <p className="today-description">{text?.description || (focusLeaves.length
      ? 'Все задания отмечены. Можно повторить сложные темы или продолжить полный чеклист.'
      : 'Открой программу и выбери, над чем хочешь поработать сегодня.')}</p>
    <div className="today-actions">{topic && <button className="primary-button" disabled={disabled} onClick={() => onStart(topic.id)}>Начать занятие</button>}
      <button className="quiet-button" onClick={onProgram}>{topic ? 'Выбрать другую тему' : 'Открыть программу'}</button></div>
    {focusLeaves.length > 0 && <p className="today-progress">{focusLeaves.filter(item => item.completed).length} из {focusLeaves.length} заданий изучено · Java Core, Streams и Messaging</p>}
  </section>
}
