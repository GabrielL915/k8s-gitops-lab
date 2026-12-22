const dateTime = new Intl.DateTimeFormat('pt-BR', {
  day: '2-digit',
  month: '2-digit',
  year: 'numeric',
  hour: '2-digit',
  minute: '2-digit',
})

const integer = new Intl.NumberFormat('pt-BR')

export function formatDateTime(date: Date): string {
  return dateTime.format(date)
}

export function formatInteger(value: number): string {
  return integer.format(value)
}
