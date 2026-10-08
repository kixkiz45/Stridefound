const MONTHS = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']

// "2026-09-11" -> "Sep 11". Parsed by hand so the day never shifts with the time zone.
export function formatShortDate(isoDate) {
  if (!isoDate) return ''
  const [, month, day] = isoDate.split('-').map(Number)
  if (!month || !day) return isoDate
  return `${MONTHS[month - 1]} ${day}`
}

// "LOST" -> "Lost"
export function formatType(type) {
  if (!type) return ''
  return type.charAt(0) + type.slice(1).toLowerCase()
}

// Place, then campus when known: "Library, NYC"
export function formatPlace(place, campus) {
  if (place && campus) return `${place}, ${campus}`
  return place || campus || ''
}
