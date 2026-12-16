import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { apiRequest } from '../api/client.js';
import { useAuth } from '../auth/AuthContext.jsx';
import Breadcrumb from '../catalog/Breadcrumb.jsx';
import { itemPath } from '../catalog/kinds.js';
import { useCatalogItem } from '../catalog/useCatalogItem.js';
import EvaluationView from './EvaluationView.jsx';

const MAX_CHARS = 4000;
const PASS_SCORE = 80; // Specchio di FeynmanRules.PASS_SCORE nel backend.

/**
 * Metodo Feynman per un argomento: si scrive la spiegazione, il coach la valuta rispetto alle lezioni
 * e si itera finché la spiegazione raggiunge la soglia. Ogni tentativo resta nello storico.
 */
export default function FeynmanPage() {
  const { user } = useAuth();
  const isStudent = user?.role === 'STUDENT';
  const { id: topicId } = useParams();
  const { item, error: topicError } = useCatalogItem('topic', topicId);
  const [session, setSession] = useState(null);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const [resetting, setResetting] = useState(false);
  const [error, setError] = useState(null);

  // Apre la sessione attiva dell'argomento (o ne crea una nuova).
  useEffect(() => {
    let cancelled = false;
    setSession(null);
    setError(null);
    apiRequest(`/topics/${topicId}/feynman/sessions`, { method: 'POST' })
      .then((s) => { if (!cancelled) setSession(s); })
      .catch((e) => { if (!cancelled) setError(e.message); });
    return () => { cancelled = true; };
  }, [topicId]);

  const newSession = async () => {
    setError(null);
    try {
      setSession(await apiRequest(`/topics/${topicId}/feynman/sessions`, { method: 'POST' }));
      setText('');
    } catch (e) {
      setError(e.message);
    }
  };

  const resetHistory = async () => {
    const confirmed = window.confirm(
      'Azzerare lo storico Feynman di questo argomento? Verranno cancellate tutte le sessioni e le spiegazioni salvate. Questa operazione non si può annullare.',
    );
    if (!confirmed) return;

    setResetting(true);
    setError(null);
    try {
      setSession(await apiRequest(`/topics/${topicId}/feynman/reset`, { method: 'POST' }));
      setText('');
    } catch (e) {
      setError(e.message);
    } finally {
      setResetting(false);
    }
  };

  const submit = async (event) => {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await apiRequest(`/feynman/sessions/${session.id}/attempts`, {
        method: 'POST',
        body: { explanation: text.trim() },
      });
      // Si ricarica la sessione: lo stato (superata o no) e lo storico arrivano dal server.
      setSession(await apiRequest(`/feynman/sessions/${session.id}`));
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  };

  if (topicError) return <section className="page-message error" role="alert"><p>{topicError}</p><Link to="/">Torna alle materie</Link></section>;
  if (!item) return <p className="centered" role="status">Caricamento…</p>;

  const passed = session?.status === 'PASSED';
  const attempts = session?.attempts ?? [];
  const last = attempts.at(-1);
  const previous = attempts.slice(0, -1).reverse();

  return (
    <section className="feynman-page">
      <Breadcrumb crumbs={item.breadcrumb} current={item.title} />
      <header className="page-heading">
        <div className="page-title">
          <p className="eyebrow">Ripasso attivo · {item.title}</p>
          <h1>Metodo Feynman</h1>
        </div>
        <div className="actions">
          {isStudent && (
            <button
              type="button"
              className="danger"
              onClick={resetHistory}
              disabled={!session || busy || resetting}
            >
              {resetting ? 'Reset…' : 'Azzera storico'}
            </button>
          )}
          <Link className="back-link" to={itemPath('topic', topicId)}>Torna all'argomento</Link>
        </div>
      </header>

      <p className="feynman-intro">
        Spiega «{item.title}» con parole semplici, come lo insegneresti a un principiante. Il coach confronta
        la tua spiegazione con le lezioni dell'argomento e indica cosa manca. Con almeno {PASS_SCORE}/100 la
        sessione è superata.
      </p>

      {error && <p className="page-message error" role="alert">{error}</p>}
      {!session && !error && <p className="loading-note" role="status">Preparazione della sessione…</p>}

      {passed && (
        <div className="feynman-passed" role="status">
          <p>
            Sessione superata con {session.bestScore}/100.
            {' '}Se anche gli esercizi dell'argomento sono superati, l'argomento risulta padroneggiato.
          </p>
          <button type="button" className="secondary" onClick={newSession}>Nuova sessione per ripassare</button>
        </div>
      )}

      {session && !passed && (
        <section className="writing-prompt">
          <div className="writing-prompt-heading">
            <span className="step-number">{String(attempts.length + 1).padStart(2, '0')}</span>
            <div>
              <p className="eyebrow">Metti a fuoco le idee</p>
              <h2>{attempts.length === 0 ? 'La tua spiegazione' : 'Rivedi la spiegazione'}</h2>
            </div>
          </div>
          <form className="feynman-form" onSubmit={submit}>
            <label className="visually-hidden" htmlFor="feynman-text">La tua spiegazione</label>
            <textarea
              id="feynman-text"
              rows={10}
              maxLength={MAX_CHARS}
              value={text}
              onChange={(e) => setText(e.target.value)}
              disabled={busy}
              placeholder="Parti dall'idea centrale. Spiega come funziona e perché è utile, come se parlassi a un principiante."
            />
            <div className="feynman-form-footer">
              <span className="muted" aria-live="polite">{text.length}/{MAX_CHARS} caratteri</span>
              <button type="submit" disabled={busy || text.trim().length === 0}>
                {busy ? 'Valutazione in corso…' : 'Valuta spiegazione'}
              </button>
            </div>
            {busy && <p className="loading-note" role="status">La valutazione può richiedere fino a un minuto.</p>}
          </form>
        </section>
      )}

      {last && <EvaluationView attempt={last} />}

      {previous.length > 0 && (
        <section className="feynman-history">
          <div className="section-heading">
            <div>
              <p className="eyebrow">Il tuo percorso</p>
              <h2>Tentativi precedenti</h2>
            </div>
          </div>
          <ul className="catalog-list">
            {previous.map((a) => (
              <li key={a.id}>
                <details>
                  <summary>
                    <span>Tentativo {a.sortOrder}</span>
                    <span className={`feynman-score small ${a.passed ? 'passed' : ''}`}>{a.score}/100</span>
                  </summary>
                  <p className="feynman-old-text">{a.explanation}</p>
                </details>
              </li>
            ))}
          </ul>
        </section>
      )}
    </section>
  );
}
