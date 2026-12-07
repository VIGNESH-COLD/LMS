import { Trash2 } from 'lucide-react'
import { parseEventDate } from '../utils/eventUtils'

function getPriorityBadgeClass(priority) {
  if (priority === 'HIGH') return 'bg-rose-500/10 text-rose-600 dark:text-rose-400'
  if (priority === 'LOW') return 'bg-slate-500/10 text-slate-600 dark:text-slate-400'
  return 'bg-orange-500/10 text-orange-600 dark:text-orange-400'
}

export default function AnnouncementCard({
  announcement,
  canDelete = false,
  onDelete,
  showTargetRole = false,
}) {
  const createdDate = parseEventDate(announcement?.createdAt)

  const handleDeleteClick = () => {
    if (!onDelete) return
    if (window.confirm('Delete this announcement?')) {
      onDelete(announcement.id)
    }
  }

  return (
    <div className="p-4 rounded-xl border-l-4 border-orange-500 bg-orange-50/30 dark:bg-orange-950/10 flex items-start justify-between gap-3">
      <div className="min-w-0 flex-1">
        <div className="flex flex-wrap items-center gap-2 mb-1">
          <h4 className="font-bold text-heading text-sm">{announcement.title}</h4>
          <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold uppercase ${getPriorityBadgeClass(announcement.priority)}`}>
            {announcement.priority || 'MEDIUM'}
          </span>
          {showTargetRole && (
            <span className="px-2 py-0.5 rounded-full text-[10px] font-bold uppercase bg-blue-500/10 text-blue-600 dark:text-blue-400">
              {announcement.targetRole || 'ALL'}
            </span>
          )}
        </div>
        <p className="text-xs text-sub mb-2 whitespace-pre-line">{announcement.content}</p>
        <p className="text-[10px] text-muted flex justify-between">
          <span>By {announcement.createdBy || 'Staff'}</span>
          <span>{createdDate ? createdDate.toLocaleDateString() : ''}</span>
        </p>
      </div>
      {canDelete && (
        <button
          type="button"
          onClick={handleDeleteClick}
          className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-500/10 transition-colors flex-shrink-0"
          title="Delete announcement"
        >
          <Trash2 className="w-4 h-4" />
        </button>
      )}
    </div>
  )
}
