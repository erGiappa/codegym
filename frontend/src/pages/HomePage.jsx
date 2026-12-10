import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiRequest } from '../api/client.js';
import ItemForm from '../catalog/ItemForm.jsx';
import { itemPath } from '../catalog/kinds.js';
import Dashboard from '../progress/Dashboard.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

/** Pagina iniziale: dashboard dei progressi, poi l'elenco delle materie (punto di ingresso del catalogo). */
export default function HomePage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const [subjects, setSubjects] = useState(null);
  const [dashboard, setDashboard] = useState(null);
  const [error, setError] = useState(null);
  const [creating, setCreating] = useState(false);

  const load = useCallback(async () => {
    try {
      const [loadedSubjects, loadedDashboard] = await Promise.all([
        apiRequest('/subjects'),
        apiRequest('/progress/dashboard'),
      ]);
      setSubjects(loadedSubjects);
      setDashboard(loadedDashboard);
    } catch (e) {
      setError(e.message);
    }
  }, []);

  useEffect(() => {
    load();
  }, [load]);

  const create = async (values) => {
    await apiRequest('/subjects', { method: 'POST', body: values });
    setCreating(false);
    await load();
  };

  return (
    <div className="home-page">
      <header className="home-heading">
        <div>
          <p className="eyebrow">Il tuo spazio di studio</p>
          <h1>Un passo alla volta.</h1>
          <p className="home-intro">Impara un concetto, mettiti alla prova, poi insegnalo a modo tuo.</p>
        </div>
      </header>

      {error && <p className="page-message error" role="alert">{error}</p>}
      {dashboard ? <Dashboard data={dashboard} /> : !error && <p className="loading-note" role="status">Caricamento dei progressi…</p>}

      <section className="subject-section" aria-labelledby="subjects-heading">
        <div className="section-heading">
          <div>
            <p className="eyebrow">Il catalogo</p>
            <h2 id="subjects-heading">Materie</h2>
          </div>
          {isAdmin && !creating && <button type="button" onClick={() => setCreating(true)}>Nuova materia</button>}
        </div>
        {isAdmin && creating && (
          <ItemForm kind="subject" submitLabel="Crea materia" onSubmit={create} onCancel={() => setCreating(false)} />
        )}
        {subjects && subjects.length === 0 && !creating && <p className="empty-note">Nessuna materia: creane una per iniziare.</p>}
        <ul className="catalog-list subject-list">
          {subjects?.map((s) => (
            <li key={s.id}>
              <Link to={itemPath('subject', s.id)}>{s.title}</Link>
              {s.description && <span className="muted">{s.description}</span>}
              <span className="catalog-arrow" aria-hidden="true">↗</span>
            </li>
          ))}
        </ul>
      </section>
    </div>
  );
}
