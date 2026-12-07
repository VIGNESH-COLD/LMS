import { useState, useEffect } from 'react'
import { eventAPI, announcementAPI } from '../services/api'
import { Megaphone, Target, Trash2, PlusCircle, Calendar, MapPin } from 'lucide-react'

const EVENT_TYPES = ['EVENT', 'WORKSHOP', 'SEMINAR', 'EXAM', 'CULTURAL', 'SPORTS', 'HOLIDAY']
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH']
const TARGET_ROLES = ['ALL', 'STUDENT', 'INSTRUCTOR']

export default function EventsAnnouncementsTab() {
  const [events, setEvents] = useState([])
  const [announcements, setAnnouncements] = useState([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState({ event: false, announcement: false })
  const [feedback, setFeedback] = useState({ type: '', text: '' })

  const [eventForm, setEventForm] = useState({
    title: '',
    description: '',
    eventDate: '',
    location: '',
    type: 'EVENT',
  })

  const [announcementForm, setAnnouncementForm] = useState({
    title: '',
    content: '',
    priority: 'MEDIUM',
    targetRole: 'ALL',
  })

  const loadData = async () => {
    try {
      const [evRes, annRes] = await Promise.all([
        eventAPI.getAll(),
        announcementAPI.getAll(),
      ])
      setEvents(evRes.data || [])
      setAnnouncements(annRes.data || [])
    } catch (err) {
      setFeedback({ type: 'error', text: err.response?.data?.error || 'Failed to load events and announcements.' })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => { loadData() }, [])

  const showMessage = (type, text) => {
    setFeedback({ type, text })
    setTimeout(() => setFeedback(prev => (prev.text === text ? { type: '', text: '' } : prev)), 4000)
  }

  const handleCreateAnnouncement = async (e) => {
    e.preventDefault()
    setSubmitting(prev => ({ ...prev, announcement: true }))
    try {
      await announcementAPI.create(announcementForm)
      setAnnouncementForm({ title: '', content: '', priority: 'MEDIUM', targetRole: 'ALL' })
      showMessage('success', 'Announcement published.')
      await loadData()
    } catch (err) {
      showMessage('error', err.response?.data?.error || 'Failed to publish announcement.')
    } finally {
      setSubmitting(prev => ({ ...prev, announcement: false }))
    }
  }

  const handleDeleteAnnouncement = async (id) => {
    try {
      await announcementAPI.delete(id)
      setAnnouncements(prev => prev.filter(a => a.id !== id))
      showMessage('success', 'Announcement deleted.')
    } catch (err) {
      showMessage('error', err.response?.data?.error || 'Failed to delete announcement.')
    }
  }

  const handleCreateEvent = async (e) => {
    e.preventDefault()
    setSubmitting(prev => ({ ...prev, event: true }))
    try {
      await eventAPI.create(eventForm)
      setEventForm({ title: '', description: '', eventDate: '', location: '', type: 'EVENT' })
      showMessage('success', 'Event created.')
      await loadData()
    } catch (err) {
      showMessage('error', err.response?.data?.error || 'Failed to create event.')
    } finally {
      setSubmitting(prev => ({ ...prev, event: false }))
    }
  }

  const handleDeleteEvent = async (id) => {
    try {
      await eventAPI.delete(id)
      setEvents(prev => prev.filter(ev => ev.id !== id))
      showMessage('success', 'Event deleted.')
    } catch (err) {
      showMessage('error', err.response?.data?.error || 'Failed to delete event.')
    }
  }

  const priorityBadge = (priority) => {
    if (priority === 'HIGH') return 'bg-rose-500/10 text-rose-600 dark:text-rose-400'
    if (priority === 'LOW') return 'bg-slate-500/10 text-slate-600 dark:text-slate-400'
    return 'bg-orange-500/10 text-orange-600 dark:text-orange-400'
  }

  return (
    <div className="space-y-6 animate-fade-in">
      {feedback.text && (
        <div className={`px-4 py-3 rounded-xl text-sm font-medium border ${
          feedback.type === 'error'
            ? 'bg-rose-500/10 border-rose-500/30 text-rose-600 dark:text-rose-400'
            : 'bg-emerald-500/10 border-emerald-500/30 text-emerald-600 dark:text-emerald-400'
        }`}>
          {feedback.text}
        </div>
      )}

      <div className="grid lg:grid-cols-2 gap-8">
        {/* Announcements Column */}
        <div className="space-y-6">
          <div className="glass-card p-6">
            <h2 className="section-title text-orange-500 flex items-center gap-2 mb-4">
              <Megaphone className="w-5 h-5" /> Post Announcement
            </h2>
            <form onSubmit={handleCreateAnnouncement} className="space-y-4">
              <div>
                <label className="label-text">Title</label>
                <input
                  className="input-field"
                  placeholder="e.g., Mid-Semester Exam Schedule Released"
                  value={announcementForm.title}
                  onChange={e => setAnnouncementForm({ ...announcementForm, title: e.target.value })}
                  required
                />
              </div>
              <div>
                <label className="label-text">Content</label>
                <textarea
                  className="input-field"
                  rows={3}
                  placeholder="Write the announcement details..."
                  value={announcementForm.content}
                  onChange={e => setAnnouncementForm({ ...announcementForm, content: e.target.value })}
                  required
                />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="label-text">Priority</label>
                  <select
                    className="input-field"
                    value={announcementForm.priority}
                    onChange={e => setAnnouncementForm({ ...announcementForm, priority: e.target.value })}
                  >
                    {PRIORITIES.map(p => <option key={p} value={p}>{p}</option>)}
                  </select>
                </div>
                <div>
                  <label className="label-text">Target Audience</label>
                  <select
                    className="input-field"
                    value={announcementForm.targetRole}
                    onChange={e => setAnnouncementForm({ ...announcementForm, targetRole: e.target.value })}
                  >
                    {TARGET_ROLES.map(r => <option key={r} value={r}>{r === 'ALL' ? 'Everyone (ALL)' : r}</option>)}
                  </select>
                </div>
              </div>
              <button
                type="submit"
                disabled={submitting.announcement}
                className="btn-primary w-full flex items-center justify-center gap-2"
              >
                <PlusCircle className="w-4 h-4" />
                {submitting.announcement ? 'Publishing...' : 'Publish Announcement'}
              </button>
            </form>
          </div>

          <div className="glass-card p-6">
            <h3 className="font-bold text-heading mb-4 flex items-center justify-between">
              <span>Published Announcements</span>
              <span className="text-xs font-semibold text-sub">{announcements.length} total</span>
            </h3>
            {loading ? (
              <p className="text-sm text-sub italic">Loading announcements...</p>
            ) : announcements.length === 0 ? (
              <p className="text-sm text-sub italic">No announcements uploaded yet.</p>
            ) : (
              <div className="space-y-3 max-h-[420px] overflow-y-auto pr-1">
                {announcements.map(a => (
                  <div key={a.id} className="p-4 rounded-xl border-l-4 border-orange-500 bg-orange-50/30 dark:bg-orange-950/10 flex items-start justify-between gap-3">
                    <div className="min-w-0 flex-1">
                      <div className="flex flex-wrap items-center gap-2 mb-1">
                        <h4 className="font-bold text-heading text-sm">{a.title}</h4>
                        <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold uppercase ${priorityBadge(a.priority)}`}>
                          {a.priority || 'MEDIUM'}
                        </span>
                        <span className="px-2 py-0.5 rounded-full text-[10px] font-bold uppercase bg-blue-500/10 text-blue-600 dark:text-blue-400">
                          {a.targetRole || 'ALL'}
                        </span>
                      </div>
                      <p className="text-xs text-sub mb-2 whitespace-pre-line">{a.content}</p>
                      <p className="text-[10px] text-muted flex justify-between">
                        <span>By {a.createdBy || 'Staff'}</span>
                        <span>{a.createdAt ? new Date(a.createdAt).toLocaleDateString() : ''}</span>
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => handleDeleteAnnouncement(a.id)}
                      className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-500/10 transition-colors flex-shrink-0"
                      title="Delete announcement"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Events Column */}
        <div className="space-y-6">
          <div className="glass-card p-6">
            <h2 className="section-title text-purple-500 flex items-center gap-2 mb-4">
              <Target className="w-5 h-5" /> Create Event
            </h2>
            <form onSubmit={handleCreateEvent} className="space-y-4">
              <div>
                <label className="label-text">Event Title</label>
                <input
                  className="input-field"
                  placeholder="e.g., AI & Cloud Workshop"
                  value={eventForm.title}
                  onChange={e => setEventForm({ ...eventForm, title: e.target.value })}
                  required
                />
              </div>
              <div>
                <label className="label-text">Description</label>
                <textarea
                  className="input-field"
                  rows={3}
                  placeholder="Describe the event..."
                  value={eventForm.description}
                  onChange={e => setEventForm({ ...eventForm, description: e.target.value })}
                />
              </div>
              <div className="grid grid-cols-2 gap-4">
                <div>
                  <label className="label-text">Date & Time</label>
                  <input
                    type="datetime-local"
                    className="input-field"
                    value={eventForm.eventDate}
                    onChange={e => setEventForm({ ...eventForm, eventDate: e.target.value })}
                    required
                  />
                </div>
                <div>
                  <label className="label-text">Type</label>
                  <select
                    className="input-field"
                    value={eventForm.type}
                    onChange={e => setEventForm({ ...eventForm, type: e.target.value })}
                  >
                    {EVENT_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
                  </select>
                </div>
              </div>
              <div>
                <label className="label-text">Location</label>
                <input
                  className="input-field"
                  placeholder="e.g., Main Auditorium / Online"
                  value={eventForm.location}
                  onChange={e => setEventForm({ ...eventForm, location: e.target.value })}
                />
              </div>
              <button
                type="submit"
                disabled={submitting.event}
                className="btn-primary w-full flex items-center justify-center gap-2"
              >
                <PlusCircle className="w-4 h-4" />
                {submitting.event ? 'Creating...' : 'Create Event'}
              </button>
            </form>
          </div>

          <div className="glass-card p-6">
            <h3 className="font-bold text-heading mb-4 flex items-center justify-between">
              <span>All Events</span>
              <span className="text-xs font-semibold text-sub">{events.length} total</span>
            </h3>
            {loading ? (
              <p className="text-sm text-sub italic">Loading events...</p>
            ) : events.length === 0 ? (
              <p className="text-sm text-sub italic">No events uploaded yet.</p>
            ) : (
              <div className="space-y-3 max-h-[420px] overflow-y-auto pr-1">
                {events.map(ev => {
                  const dateObj = ev.eventDate ? new Date(ev.eventDate) : null
                  const isPast = dateObj && dateObj < new Date()
                  return (
                    <div key={ev.id} className="p-4 rounded-xl border-l-4 border-purple-500 bg-purple-50/30 dark:bg-purple-950/10 flex items-start justify-between gap-3">
                      <div className="flex items-start gap-3 min-w-0 flex-1">
                        {dateObj && (
                          <div className="w-12 h-12 bg-white dark:bg-black/20 rounded-lg flex flex-col items-center justify-center border border-purple-100 dark:border-purple-500/20 flex-shrink-0">
                            <span className="text-[10px] font-bold text-purple-600">
                              {dateObj.toLocaleString('default', { month: 'short' }).toUpperCase()}
                            </span>
                            <span className="text-lg font-bold text-heading leading-none">{dateObj.getDate()}</span>
                          </div>
                        )}
                        <div className="min-w-0 flex-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <h4 className="font-bold text-heading text-sm">{ev.title}</h4>
                            <span className="px-2 py-0.5 rounded-full text-[10px] font-bold uppercase bg-purple-500/10 text-purple-600 dark:text-purple-400">
                              {ev.type || 'EVENT'}
                            </span>
                            {isPast && (
                              <span className="px-2 py-0.5 rounded-full text-[10px] font-bold uppercase bg-slate-500/10 text-slate-500">
                                Past
                              </span>
                            )}
                          </div>
                          {ev.description && <p className="text-xs text-sub mt-1 whitespace-pre-line">{ev.description}</p>}
                          <div className="flex flex-wrap items-center gap-3 text-[10px] text-muted mt-2">
                            {dateObj && (
                              <span className="flex items-center gap-1">
                                <Calendar className="w-3 h-3" /> {dateObj.toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' })}
                              </span>
                            )}
                            {ev.location && (
                              <span className="flex items-center gap-1">
                                <MapPin className="w-3 h-3" /> {ev.location}
                              </span>
                            )}
                            <span>By {ev.createdBy || 'Staff'}</span>
                          </div>
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() => handleDeleteEvent(ev.id)}
                        className="p-1.5 rounded-lg text-rose-500 hover:bg-rose-500/10 transition-colors flex-shrink-0"
                        title="Delete event"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  )
                })}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
