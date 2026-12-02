import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiRequest } from '../api/client.js';
import ItemForm from '../catalog/ItemForm.jsx';
import { itemPath } from '../catalog/kinds.js';

/** Elenco delle materie: punto di ingresso del catalogo. */
export default function HomePage() {
  const [subjects, setSubjects] = useState(null);
  const [error, setError] = useState(null);
  const [creating, setCreating] = useState(false);

  const load = useCallback(async () => {
    try {
      setSubjects(await apiRequest('/subjects'));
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
    <section className="card">
      <div className="page-head">
        <h1>Materie</h1>
        {!creating && <button type="button" onClick={() => setCreating(true)}>Nuova materia</button>}
      </div>
      {creating && (
        <ItemForm kind="subject" submitLabel="Crea materia" onSubmit={create} onCancel={() => setCreating(false)} />
      )}
      {error && <p className="error">{error}</p>}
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
  );
}
