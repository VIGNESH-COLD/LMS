import { lazy, Suspense } from 'react'
import { Routes, Route, Navigate } from 'react-router-dom'
import { useAuth } from './context/AuthContext'
import DashboardLayout from './components/DashboardLayout'

const LoginPage = lazy(() => import('./pages/LoginPage'))
const StudentDashboard = lazy(() => import('./pages/StudentDashboard'))
const InstructorDashboard = lazy(() => import('./pages/InstructorDashboard'))
const AdminDashboard = lazy(() => import('./pages/AdminDashboard'))
const CoursePage = lazy(() => import('./pages/CoursePage'))
const QuizPage = lazy(() => import('./pages/QuizPage'))
const ResultsPage = lazy(() => import('./pages/ResultsPage'))

const PageLoader = () => (
  <div className="flex items-center justify-center min-h-screen">
    <div className="animate-spin rounded-full h-12 w-12 border-t-2 border-b-2 border-primary-500"></div>
  </div>
)

function ProtectedRoute({ children, roles }) {
  const { user, loading } = useAuth()
  if (loading) return <PageLoader />
  if (!user) return <Navigate to="/login" />
  if (roles && !roles.includes(user.role)) return <Navigate to="/login" />
  return children
}

export default function App() {
  return (
    <div className="min-h-screen transition-colors duration-300">
      <Suspense fallback={<PageLoader />}>
        <Routes>
          <Route path="/" element={<Navigate to="/login" />} />
          <Route path="/login" element={<LoginPage />} />
          
          <Route path="/admin" element={<ProtectedRoute roles={['ADMIN']}><DashboardLayout><AdminDashboard /></DashboardLayout></ProtectedRoute>} />
          <Route path="/student" element={<ProtectedRoute roles={['STUDENT']}><DashboardLayout><StudentDashboard /></DashboardLayout></ProtectedRoute>} />
          <Route path="/instructor" element={<ProtectedRoute roles={['INSTRUCTOR']}><DashboardLayout><InstructorDashboard /></DashboardLayout></ProtectedRoute>} />
          
          <Route path="/course/:id" element={<ProtectedRoute><DashboardLayout><CoursePage /></DashboardLayout></ProtectedRoute>} />
          <Route path="/quiz/:id" element={<ProtectedRoute roles={['STUDENT']}><DashboardLayout><QuizPage /></DashboardLayout></ProtectedRoute>} />
          <Route path="/results" element={<ProtectedRoute><DashboardLayout><ResultsPage /></DashboardLayout></ProtectedRoute>} />
          
          <Route path="*" element={<Navigate to="/login" />} />
        </Routes>
      </Suspense>
    </div>
  )
}
