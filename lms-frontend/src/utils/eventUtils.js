export function parseEventDate(eventDate) {
  if (!eventDate) return null
  let d
  if (typeof eventDate === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(eventDate.trim())) {
    d = new Date(`${eventDate.trim()}T00:00:00`)
  } else {
    d = new Date(eventDate)
  }
  return Number.isNaN(d.getTime()) ? null : d
}

export function isEventPast(eventDate) {
  const d = parseEventDate(eventDate)
  const startOfToday = new Date()
  startOfToday.setHours(0, 0, 0, 0)
  return d !== null && d < startOfToday
}

export function sortEventsUpcomingFirst(events = []) {
  return [...events].sort((a, b) => {
    const da = parseEventDate(a?.eventDate)
    const db = parseEventDate(b?.eventDate)

    if (da === null && db === null) return 0
    if (da === null) return 1
    if (db === null) return -1

    const aPast = isEventPast(a.eventDate)
    const bPast = isEventPast(b.eventDate)

    if (aPast !== bPast) {
      return aPast ? 1 : -1
    }

    return aPast ? db.getTime() - da.getTime() : da.getTime() - db.getTime()
  })
}
