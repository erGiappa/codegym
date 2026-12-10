import { lazy, Suspense } from 'react';
import { Link, Navigate, Route, Routes } from 'react-router-dom';
import { useAuth } from './auth/AuthContext.jsx';
import LoginPage from './pages/LoginPage.jsx';
import HomePage from './pages/HomePage.jsx';
import ContainerPage from './pages/ContainerPage.jsx';
import LessonPage from './pages/LessonPage.jsx';
import FeynmanPage from './feynman/FeynmanPage.jsx';
import ProposalsPage from './proposals/ProposalsPage.jsx';

// L'editor Monaco pesa molto: la pagina dell'esercizio si carica solo quando serve.
const ExercisePage = lazy(() => import('./pages/ExercisePage.jsx'));

function RequireAuth({ children }) {
  const { user } = useAuth();
  return user ? children : <Navigate to="/login" replace />;
}

export default function App() {
  const { user, loading, logout } = useAuth();

  if (loading) {
    return <main className="loading-screen"><p className="centered" role="status">Caricamento…</p></main>;
  }

  return (
    <>
      {user && (
        <header className="topbar">
          <div className="topbar-inner">
            <Link to="/" className="brand" aria-label="Code Gym, pagina iniziale">
              <span className="brand-mark" aria-hidden="true">cg</span>
              <span className="brand-name">code<span>gym</span></span>
            </Link>
            <div className="topbar-user">
              {user.role === 'ADMIN' && <Link to="/proposals" className="link-button">Proposte</Link>}
              <span className="user-name">{user.username}</span>
              <button type="button" className="link-button" onClick={logout}>
                Esci
              </button>
            </div>
          </div>
        </header>
      )}
      <main className="app-main">
        <Routes>
          <Route path="/login" element={user ? <Navigate to="/" replace /> : <LoginPage />} />
          <Route path="/" element={<RequireAuth><HomePage /></RequireAuth>} />
          <Route path="/subjects/:id" element={<RequireAuth><ContainerPage kind="subject" /></RequireAuth>} />
          <Route path="/modules/:id" element={<RequireAuth><ContainerPage kind="module" /></RequireAuth>} />
          <Route path="/topics/:id" element={<RequireAuth><ContainerPage kind="topic" /></RequireAuth>} />
          <Route path="/topics/:id/feynman" element={<RequireAuth><FeynmanPage /></RequireAuth>} />
          <Route path="/proposals" element={<RequireAuth><ProposalsPage /></RequireAuth>} />
          <Route path="/lessons/:id" element={<RequireAuth><LessonPage /></RequireAuth>} />
          <Route path="/exercises/:id" element={<RequireAuth><Suspense fallback={<p className="centered" role="status">Caricamento…</p>}><ExercisePage /></Suspense></RequireAuth>} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </main>
    </>
  );
}
