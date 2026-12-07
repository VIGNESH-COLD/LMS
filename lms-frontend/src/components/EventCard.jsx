import { Calendar, MapPin, Trash2 } from 'lucide-react'
import { parseEventDate, isEventPast } from '../utils/eventUtils'

export default function EventCard({
  event,
  canDelete = false,
  onDelete,
  showStatusBadge = true,
}) {
  const validDate = parseEventDate(event?.eventDate)
  const past = isEventPast(event?.eventDate)

  const handleDeleteClick = () => {
    if (!onDelete) return
    if (window.confirm('Delete this event?')) {
      onDelete(event.id)
    }
  }

  return (
    <div className="p-4 rounded-xl border-l-4 border-purple-500 bg-purple-50/30 dark:bg-purple-950/10 flex items-start justify-between gap-3">
      <div className="flex items-start gap-3 min-w-0 flex-1">
        {validDate && (
          <div className="w-12 h-12 bg-white dark:bg-black/20 rounded-lg flex flex-col items-center justify-center border border-purple-100 dark:border-purple-500/20 flex-shrink-0">
            <span className="text-[10px] font-bold text-purple-600">
              {validDate.toLocaleString('default', { month: 'short' }).toUpperCase()}
            </span>
            <span className="text-lg font-bold text-heading leading-none">{validDate.getDate()}</span>
          </div>
        )}
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-2">
            <h4 className="font-bold text-heading text-sm">{event.title}</h4>
            <span className="px-2 py-0.5 rounded-full text-[10px] font-bold uppercase bg-purple-500/10 text-purple-600 dark:text-purple-400">
              {event.type || 'EVENT'}
            </span>
            {showStatusBadge && validDate !== null && (
              <span
                className={`px-2 py-0.5 rounded-full text-[10px] font-bold uppercase ${
                  past
                    ? 'bg-slate-500/10 text-slate-500'
                    : 'bg-emerald-500/10 text-emerald-600 dark:text-emerald-400'
                }`}
              >
                {past ? 'Past' : 'Upcoming'}
              </span>
            )}
          </div>
          {event.description && (
            <p className="text-xs text-sub mt-1 whitespace-pre-line">{event.description}</p>
          )}
          <div className="flex flex-wrap items-center gap-3 text-[10px] text-muted mt-2">
            {validDate && (
              <span className="flex items-center gap-1">
                <Calendar className="w-3 h-3" />{' '}
                {validDate.toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })}
              </span>
            )}
            {event.location && (
              <span className="flex items-center gap-1">
                <MapPin className="w-3 h-3" /> {event.location}
              </span>
            )}
            <span>By {event.createdBy || 'Staff'}</span>
          </div>
        </div>
      </div>
      {canDelete && (
        <button
          type="button"
          onClick={handleDeleteClick}
          className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-500/10 transition-colors flex-shrink-0"
          title="Delete event"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      )}
    </div>
  )
}
