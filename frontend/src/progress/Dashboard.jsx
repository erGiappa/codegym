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
  const completion = overview.totalTopics ? (mastered / overview.totalTopics) * 100 : 0;

  return (
    <div className="dashboard">
      <section className="progress-overview" aria-labelledby="progress-heading">
        <div className="overview-heading">
          <div>
            <p className="eyebrow">Il quadro generale</p>
            <h2 id="progress-heading">Il tuo avanzamento</h2>
          </div>
          <p className="progress-summary">
            <strong>{mastered}</strong> di {overview.totalTopics} argomenti completati
            <span>{overview.solvedExercises} di {overview.totalExercises} esercizi superati</span>
          </p>
        </div>
        <div className="stats-grid">
          {TOPIC_STATUSES.map((s) => (
            <div key={s} className={`stat stat-${s.toLowerCase()}`}>
              <span className="stat-value">{overview.topicsByStatus[s]}</span>
              <span className="stat-label">{STATUS_LABEL[s]}</span>
            </div>
          ))}
        </div>
        <div
          className="progress-track"
          role="progressbar"
          aria-label="Argomenti padroneggiati"
          aria-valuemin="0"
          aria-valuemax={overview.totalTopics || 1}
          aria-valuenow={mastered}
          aria-valuetext={`${mastered} di ${overview.totalTopics} argomenti`}
        >
          <div
            className="progress-fill"
            style={{ width: `${completion}%` }}
          />
        </div>
      </section>

      <div className="dashboard-grid">
        <section className="dashboard-section recent-section" aria-labelledby="recent-heading">
          <div className="section-heading">
            <div>
              <p className="eyebrow">Riprendi da dove eri</p>
              <h2 id="recent-heading">Argomenti recenti</h2>
            </div>
          </div>
          {recentTopics.length === 0 && <p className="empty-note">Nessuna attività ancora: apri una lezione o prova un esercizio.</p>}
          <ul className="catalog-list recent-list">
            {recentTopics.map((t) => (
              <li key={t.topicId}>
                <Link to={itemPath('topic', t.topicId)}>{t.title}<span aria-hidden="true">↗</span></Link>
                <span className="muted">{pathText(t.path.slice(0, -1))}</span>
                <span className={`status-badge ${t.status}`}>{STATUS_LABEL[t.status]}</span>
              </li>
            ))}
          </ul>
        </section>

        <aside className="dashboard-queues" aria-label="Attività da completare">
          <section className="dashboard-section queue-section" aria-labelledby="pending-heading">
            <div className="section-heading">
              <div>
                <p className="eyebrow">Pratica</p>
                <h2 id="pending-heading">Da esercitare</h2>
              </div>
            </div>
            {pendingExercises.length === 0 && overview.totalExercises > 0 && (
              <p className="empty-note">Tutti gli esercizi sono stati superati.</p>
            )}
            {pendingExercises.length === 0 && overview.totalExercises === 0 && (
              <p className="empty-note">Non ci sono ancora esercizi.</p>
            )}
            <ul className="catalog-list queue-list">
              {pendingExercises.map((e) => (
                <li key={e.exerciseId}>
                  <Link to={`/exercises/${e.exerciseId}`}>{e.title}</Link>
                  <span className="muted">{pathText(e.path)}</span>
                </li>
              ))}
            </ul>
          </section>

          <section className="dashboard-section queue-section" aria-labelledby="feynman-heading">
            <div className="section-heading">
              <div>
                <p className="eyebrow">Consolida</p>
                <h2 id="feynman-heading">Ripassi Feynman</h2>
              </div>
            </div>
            {feynmanReviews.length === 0 && (
              <p className="empty-note">Nessuna spiegazione da riprendere. Scegli un argomento e insegnalo a modo tuo.</p>
            )}
            <ul className="catalog-list queue-list">
              {feynmanReviews.map((r) => (
                <li key={r.sessionId}>
                  <Link to={`/topics/${r.topicId}/feynman`}>{r.title}</Link>
                  <span className="muted">Miglior punteggio: {r.bestScore}/100 · {pathText(r.path.slice(0, -1))}</span>
                </li>
              ))}
            </ul>
          </section>
        </aside>
      </div>
    </div>
  );
}
