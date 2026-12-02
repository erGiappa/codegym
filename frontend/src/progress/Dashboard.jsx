import { Link } from 'react-router-dom';
import { itemPath } from '../catalog/kinds.js';
import { STATUS_LABEL, TOPIC_STATUSES } from './statuses.js';

/** Percorso leggibile: "Materia › Modulo › Argomento". */
function pathText(crumbs) {
  return crumbs.map((c) => c.title).join(' › ');
}

/** Dashboard: avanzamento, ultimi argomenti, esercizi in sospeso e ripassi. */
export default function Dashboard({ data }) {
  const { overview, recentTopics, pendingExercises, feynmanReviews } = data;
  const mastered = overview.topicsByStatus.MASTERED;

  return (
    <>
      <section className="dashboard-section">
        <h2>Avanzamento</h2>
        <div className="stats-grid">
          {TOPIC_STATUSES.map((s) => (
            <div key={s} className="stat">
              <span className="stat-value">{overview.topicsByStatus[s]}</span>
              <span className="stat-label">{STATUS_LABEL[s]}</span>
            </div>
          ))}
        </div>
        <p className="muted">
          {mastered} di {overview.totalTopics} argomenti padroneggiati · {overview.solvedExercises} di{' '}
          {overview.totalExercises} esercizi superati
        </p>
        <div className="progress-track" role="img" aria-label={`${mastered} argomenti su ${overview.totalTopics} padroneggiati`}>
          <div
            className="progress-fill"
            style={{ width: `${overview.totalTopics ? (mastered / overview.totalTopics) * 100 : 0}%` }}
          />
        </div>
      </section>

      <section className="dashboard-section">
        <h2>Ultimi argomenti</h2>
        {recentTopics.length === 0 && <p className="muted">Nessuna attività ancora: apri una lezione o esegui un esercizio.</p>}
        <ul className="catalog-list">
          {recentTopics.map((t) => (
            <li key={t.topicId}>
              <Link to={itemPath('topic', t.topicId)}>{t.title}</Link>
              <span className={`status-badge ${t.status}`}>{STATUS_LABEL[t.status]}</span>
              <span className="muted">{pathText(t.path.slice(0, -1))}</span>
            </li>
          ))}
        </ul>
      </section>

      <section className="dashboard-section">
        <h2>Esercizi in sospeso</h2>
        {pendingExercises.length === 0 && overview.totalExercises > 0 && (
          <p className="muted">Tutti gli esercizi sono stati superati.</p>
        )}
        {pendingExercises.length === 0 && overview.totalExercises === 0 && (
          <p className="muted">Nessun esercizio ancora creato.</p>
        )}
        <ul className="catalog-list">
          {pendingExercises.map((e) => (
            <li key={e.exerciseId}>
              <Link to={`/exercises/${e.exerciseId}`}>{e.title}</Link>
              <span className="muted">{pathText(e.path)}</span>
            </li>
          ))}
        </ul>
      </section>

      <section className="dashboard-section">
        <h2>Ripassi Feynman</h2>
        {feynmanReviews.length === 0 && (
          <p className="muted">Nessuna spiegazione in sospeso. Apri un argomento e prova a spiegarlo con il metodo Feynman.</p>
        )}
        <ul className="catalog-list">
          {feynmanReviews.map((r) => (
            <li key={r.sessionId}>
              <Link to={`/topics/${r.topicId}/feynman`}>{r.title}</Link>
              <span className="muted">Miglior punteggio: {r.bestScore}/100 · {pathText(r.path.slice(0, -1))}</span>
            </li>
          ))}
        </ul>
      </section>
    </>
  );
}
