import { useCallback, useEffect, useState } from 'react';
import { Link, Navigate } from 'react-router-dom';
import Markdown from 'react-markdown';
import { apiRequest } from '../api/client.js';
import { useAuth } from '../auth/AuthContext.jsx';

const KIND_LABELS = {
  EXERCISE_CREATE: 'Nuovo esercizio',
  LESSON_EDIT: 'Modifica lezione',
  PROGRESS_MASTERED: 'Argomento padroneggiato',
};

const STATUS_LABELS = { PENDING: 'In attesa', APPROVED: 'Approvata', REJECTED: 'Rifiutata' };

/**
 * Coda delle proposte del coach. Il coach non modifica nulla: qui l'admin vede il contenuto proposto
 * e decide. Approvare esegue la modifica con gli stessi servizi di sempre; rifiutare non tocca nulla.
 */
export default function ProposalsPage() {
  const { user } = useAuth();
  const [filter, setFilter] = useState('PENDING');
  const [proposals, setProposals] = useState(null);
  const [error, setError] = useState(null);

  const load = useCallback(async () => {
    setError(null);
    try {
      const query = filter === 'PENDING' ? '?status=PENDING' : '';
      setProposals(await apiRequest(`/proposals${query}`));
    } catch (e) {
      setError(e.message);
    }
  }, [filter]);

  useEffect(() => { load(); }, [load]);

  if (user?.role !== 'ADMIN') return <Navigate to="/" replace />;

  return (
    <section className="card">
      <div className="page-head">
        <h1>Proposte del coach</h1>
        <div className="actions">
          <button type="button" className={filter === 'PENDING' ? '' : 'secondary'} onClick={() => setFilter('PENDING')}>In attesa</button>
          <button type="button" className={filter === 'ALL' ? '' : 'secondary'} onClick={() => setFilter('ALL')}>Tutte</button>
        </div>
      </div>
      <p className="muted">
        Il coach propone soltanto: nulla cambia finché non approvi. Approvando, la modifica viene eseguita come una
        normale modifica manuale.
      </p>
      {error && <p className="error">{error}</p>}
      {proposals === null && !error && <p>Caricamento…</p>}
      {proposals?.length === 0 && <p className="muted">Nessuna proposta {filter === 'PENDING' ? 'in attesa' : ''}.</p>}
      {proposals?.map((p) => (
        <ProposalCard key={p.id} proposal={p} onDecided={load} />
      ))}
    </section>
  );
}

function ProposalCard({ proposal, onDecided }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  const pending = proposal.status === 'PENDING';

  const decide = async (action) => {
    setBusy(true);
    setError(null);
    try {
      await apiRequest(`/proposals/${proposal.id}/${action}`, { method: 'POST' });
      onDecided();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <article className="proposal-card">
      <div className="proposal-head">
        <span className={`proposal-kind kind-${proposal.kind.toLowerCase()}`}>{KIND_LABELS[proposal.kind]}</span>
        <span className="muted small">{STATUS_LABELS[proposal.status]} · {new Date(proposal.createdAt).toLocaleString('it-IT')}</span>
      </div>
      <h2>{proposal.label}</h2>
      <p className="muted small">{proposal.topicPath}</p>
      <p><strong>Motivo del coach:</strong> {proposal.reason || '—'}</p>

      <ProposalPreview proposal={proposal} />

      {error && <p className="error">{error}</p>}
      {pending && (
        <div className="actions">
          <button type="button" disabled={busy} onClick={() => decide('approve')}>
            {busy ? 'Attendi…' : 'Approva'}
          </button>
          <button type="button" className="secondary" disabled={busy} onClick={() => decide('reject')}>Rifiuta</button>
        </div>
      )}
    </article>
  );
}

function ProposalPreview({ proposal }) {
  if (proposal.kind === 'EXERCISE_CREATE') {
    const { statement, starterCode, tests } = proposal.payload;
    return (
      <div className="proposal-body">
        <div className="markdown"><Markdown>{statement || ''}</Markdown></div>
        {starterCode && <pre className="proposal-code">{starterCode}</pre>}
        <table className="proposal-tests">
          <thead><tr><th>Input</th><th>Output atteso</th></tr></thead>
          <tbody>
            {(tests || []).map((t, i) => (
              <tr key={i}><td><code>{t.stdin || '∅'}</code></td><td><code>{t.expectedOutput}</code></td></tr>
            ))}
          </tbody>
        </table>
        <p className="muted small">Controlla che gli output attesi siano corretti: il coach può sbagliarsi.</p>
      </div>
    );
  }
  if (proposal.kind === 'LESSON_EDIT') {
    return <LessonDiff proposal={proposal} />;
  }
  return (
    <p className="muted">
      Propone di segnare l'argomento come padroneggiato. Approvando, lo stato resta «Padroneggiato» anche se le regole
      non lo prevedono.
    </p>
  );
}

function LessonDiff({ proposal }) {
  const [current, setCurrent] = useState(null);
  const [missing, setMissing] = useState(false);

  useEffect(() => {
    apiRequest(`/lessons/${proposal.targetId}`)
      .then(setCurrent)
      .catch(() => setMissing(true));
  }, [proposal.targetId]);

  const changedSinceProposal = current && proposal.status === 'PENDING' && current.version !== proposal.baseVersion;

  return (
    <div className="proposal-body">
      {missing && <p className="error">La lezione non esiste più: l'approvazione non è possibile.</p>}
      {changedSinceProposal && (
        <p className="error">La lezione è cambiata dopo la proposta: l'approvazione verrà rifiutata. Puoi solo rifiutarla.</p>
      )}
      {proposal.payload.title !== current?.title && current && (
        <p><strong>Titolo:</strong> {current.title} → {proposal.payload.title}</p>
      )}
      <h3 className="small">Nuovo contenuto</h3>
      <div className="markdown"><Markdown>{proposal.payload.content || ''}</Markdown></div>
      {current && (
        <details>
          <summary className="muted small">Contenuto attuale</summary>
          <div className="markdown"><Markdown>{current.content || ''}</Markdown></div>
        </details>
      )}
      {current && <p className="muted small"><Link to={`/lessons/${proposal.targetId}`}>Apri la lezione</Link></p>}
    </div>
  );
}
