import { lazy, Suspense } from 'react';
import { Link, Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth/AuthContext.jsx';
import LoginPage from './pages/LoginPage.jsx';
import SystemStatusPage from './pages/SystemStatusPage.jsx';
import HomePage from './pages/HomePage.jsx';
import ContainerPage from './pages/ContainerPage.jsx';
import LessonPage from './pages/LessonPage.jsx';

// L'editor Monaco pesa molto: la pagina dell'esercizio si carica solo quando serve.
const ExercisePage = lazy(() => import('./pages/ExercisePage.jsx'));

function RequireAuth({ children }) {
  const { user } = useAuth();
  return user ? children : <Navigate to="/login" replace />;
}

export default function App() {
  const { user, loading, logout } = useAuth();

  if (loading) {
    return <p className="centered">Caricamento…</p>;
  }

  return (
    <>
      {user && (
        <header className="topbar">
          <Link to="/" className="brand">CODE GYM</Link>
          <span className="topbar-user">
            <Link to="/status">Stato</Link>
            {user.username}
            <button type="button" className="link-button" onClick={logout}>
              Esci
            </button>
          </span>
        </header>
      )}
      <main>
        <Routes>
          <Route path="/login" element={user ? <Navigate to="/" replace /> : <LoginPage />} />
          <Route path="/" element={<RequireAuth><HomePage /></RequireAuth>} />
          <Route path="/subjects/:id" element={<RequireAuth><ContainerPage kind="subject" /></RequireAuth>} />
          <Route path="/modules/:id" element={<RequireAuth><ContainerPage kind="module" /></RequireAuth>} />
          <Route path="/topics/:id" element={<RequireAuth><ContainerPage kind="topic" /></RequireAuth>} />
          <Route path="/lessons/:id" element={<RequireAuth><LessonPage /></RequireAuth>} />
          <Route path="/exercises/:id" element={<RequireAuth><Suspense fallback={<p className="centered">Caricamento…</p>}><ExercisePage /></Suspense></RequireAuth>} />
          <Route path="/status" element={<RequireAuth><SystemStatusPage /></RequireAuth>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  );
}
