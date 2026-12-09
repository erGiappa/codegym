import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { apiRequest } from '../api/client.js';
import ExerciseForm from './ExerciseForm.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

/** Elenco degli esercizi di un argomento, con creazione inline. */
export default function ExercisesSection({ topicId }) {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const [exercises, setExercises] = useState(null);
  const [creating, setCreating] = useState(false);
  const [error, setError] = useState(null);

  const load = useCallback(async () => {
    try {
      setExercises(await apiRequest(`/topics/${topicId}/exercises`));
    } catch (e) {
      setError(e.message);
    }
  }, [topicId]);

  useEffect(() => {
    load();
  }, [load]);

  const create = async (values) => {
    await apiRequest(`/topics/${topicId}/exercises`, { method: 'POST', body: values });
    setCreating(false);
    await load();
  };

  return (
    <>
      <div className="page-head">
        <h2>Esercizi</h2>
        {isAdmin && !creating && <button type="button" onClick={() => setCreating(true)}>Nuovo esercizio</button>}
      </div>
      {isAdmin && creating && (
        <ExerciseForm submitLabel="Crea esercizio" onSubmit={create} onCancel={() => setCreating(false)} />
      )}
      {error && <p className="error">{error}</p>}
      {exercises && exercises.length === 0 && !creating && <p className="muted">Nessun esercizio.</p>}
      <ul className="catalog-list">
        {exercises?.map((x) => (
          <li key={x.id}>
            <Link to={`/exercises/${x.id}`}>{x.title}</Link>
          </li>
        ))}
      </ul>
    </>
  );
}
