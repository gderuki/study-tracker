export function formatDuration(millis: number | null) {
  if (millis === null) return 'Нет данных'
  if (millis > 0 && millis < 1000) return 'Меньше секунды'
  const seconds = Math.floor(millis / 1000)
  const hours = Math.floor(seconds / 3600)
  const minutes = Math.floor(seconds % 3600 / 60)
  return `${hours > 0 ? `${hours} ч ` : ''}${minutes} мин ${seconds % 60} сек`
}
