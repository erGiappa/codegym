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
    <>
      <section className="card">
        <h1>Dashboard</h1>
        {error && <p className="error">{error}</p>}
        {dashboard ? <Dashboard data={dashboard} /> : !error && <p>Caricamento…</p>}
      </section>

      <section className="card">
        <div className="page-head">
          <h2>Materie</h2>
          {isAdmin && !creating && <button type="button" onClick={() => setCreating(true)}>Nuova materia</button>}
        </div>
        {isAdmin && creating && (
          <ItemForm kind="subject" submitLabel="Crea materia" onSubmit={create} onCancel={() => setCreating(false)} />
        )}
        {subjects && subjects.length === 0 && !creating && <p className="muted">Nessuna materia: creane una per iniziare.</p>}
        <ul className="catalog-list">
          {subjects?.map((s) => (
            <li key={s.id}>
              <Link to={itemPath('subject', s.id)}>{s.title}</Link>
              {s.description && <span className="muted">{s.description}</span>}
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
