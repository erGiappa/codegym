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
      <div className="section-heading exercise-section-heading">
        <div>
          <p className="eyebrow">Pratica</p>
          <h2>Esercizi</h2>
        </div>
        {isAdmin && !creating && <button type="button" onClick={() => setCreating(true)}>Nuovo esercizio</button>}
      </div>
      {isAdmin && creating && (
        <ExerciseForm submitLabel="Crea esercizio" onSubmit={create} onCancel={() => setCreating(false)} />
      )}
      {error && <p className="page-message error" role="alert">{error}</p>}
      {exercises && exercises.length === 0 && !creating && <p className="empty-note">Nessun esercizio in questo argomento.</p>}
      <ul className="catalog-list exercise-list">
        {exercises?.map((x) => (
          <li key={x.id}>
            <Link to={`/exercises/${x.id}`}>{x.title}<span aria-hidden="true">↗</span></Link>
          </li>
        ))}
      </ul>
    </>
  );
}
