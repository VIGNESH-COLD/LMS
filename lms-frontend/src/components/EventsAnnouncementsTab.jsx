import { useState, useEffect, useRef } from 'react'
import { useAuth } from '../context/AuthContext'
import { eventAPI, announcementAPI } from '../services/api'
import { Megaphone, Target, PlusCircle } from 'lucide-react'
import { sortEventsUpcomingFirst } from '../utils/eventUtils'
import AnnouncementCard from './AnnouncementCard'
import EventCard from './EventCard'

const EVENT_TYPES = ['EVENT', 'WORKSHOP', 'SEMINAR', 'EXAM', 'CULTURAL', 'SPORTS', 'HOLIDAY']
const PRIORITIES = ['LOW', 'MEDIUM', 'HIGH']
const TARGET_ROLES = ['ALL', 'STUDENT', 'INSTRUCTOR']

export default function EventsAnnouncementsTab() {
  const { user } = useAuth()
  const [events, setEvents] = useState([])
  const [announcements, setAnnouncements] = useState([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState({ event: false, announcement: false })
  const [feedback, setFeedback] = useState({ type: '', text: '' })
  const feedbackTimerRef = useRef(null)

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
      setEvents(sortEventsUpcomingFirst(evRes.data || []))
      setAnnouncements(annRes.data || [])
    } catch (err) {
      setFeedback({ type: 'error', text: err.response?.data?.error || 'Failed to load events and announcements.' })
    } finally {
      setLoading(false)
    }
  }

  useEffect(() => {
    loadData()
    return () => {
      if (feedbackTimerRef.current) {
        clearTimeout(feedbackTimerRef.current)
      }
    }
  }, [])

  const showMessage = (type, text) => {
    if (feedbackTimerRef.current) {
      clearTimeout(feedbackTimerRef.current)
    }
    setFeedback({ type, text })
    feedbackTimerRef.current = setTimeout(() => {
      setFeedback(prev => (prev.text === text ? { type: '', text: '' } : prev))
    }, 4000)
  }

  const canDelete = (item) =>
    user?.role === 'ADMIN' || (item?.createdById != null && item.createdById === user?.id)

  const handleCreateAnnouncement = async (e) => {
    e.preventDefault()
    setSubmitting(prev => ({ ...prev, announcement: true }))
    try {
      const res = await announcementAPI.create(announcementForm)
      setAnnouncements(prev => [res.data, ...prev])
      setAnnouncementForm({ title: '', content: '', priority: 'MEDIUM', targetRole: 'ALL' })
      showMessage('success', 'Announcement published.')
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
      const res = await eventAPI.create(eventForm)
      setEvents(prev => sortEventsUpcomingFirst([...prev, res.data]))
      setEventForm({ title: '', description: '', eventDate: '', location: '', type: 'EVENT' })
      showMessage('success', 'Event created.')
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

  const sortedEvents = sortEventsUpcomingFirst(events)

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
                  <AnnouncementCard
                    key={a.id}
                    announcement={a}
                    canDelete={canDelete(a)}
                    onDelete={handleDeleteAnnouncement}
                    showTargetRole={true}
                  />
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
                {sortedEvents.map(ev => (
                  <EventCard
                    key={ev.id}
                    event={ev}
                    canDelete={canDelete(ev)}
                    onDelete={handleDeleteEvent}
                    showStatusBadge={true}
                  />
                ))}
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  )
}
