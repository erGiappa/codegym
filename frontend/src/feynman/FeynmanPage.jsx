import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { apiRequest } from '../api/client.js';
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
  const { id: topicId } = useParams();
  const { item, error: topicError } = useCatalogItem('topic', topicId);
  const [session, setSession] = useState(null);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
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

  if (topicError) return <section className="card"><p className="error">{topicError}</p><Link to="/">Torna alle materie</Link></section>;
  if (!item) return <p className="centered">Caricamento…</p>;

  const passed = session?.status === 'PASSED';
  const attempts = session?.attempts ?? [];
  const last = attempts.at(-1);
  const previous = attempts.slice(0, -1).reverse();

  return (
    <section className="card">
      <Breadcrumb crumbs={item.breadcrumb} current={item.title} />
      <div className="page-head">
        <h1>Metodo Feynman</h1>
        <Link to={itemPath('topic', topicId)}>Torna all'argomento</Link>
      </div>

      <p className="muted">
        Spiega «{item.title}» con parole semplici, come lo insegneresti a un principiante. Il coach confronta
        la tua spiegazione con le lezioni dell'argomento e indica cosa manca. Con almeno {PASS_SCORE}/100 la
        sessione è superata.
      </p>

      {error && <p className="error">{error}</p>}
      {!session && !error && <p>Caricamento…</p>}

      {passed && (
        <div className="feynman-passed">
          <p>
            Sessione superata con {session.bestScore}/100.
            {' '}Se anche gli esercizi dell'argomento sono superati, l'argomento risulta padroneggiato.
          </p>
          <button type="button" className="secondary" onClick={newSession}>Nuova sessione per ripassare</button>
        </div>
      )}

      {session && !passed && (
        <form className="feynman-form" onSubmit={submit}>
          <label htmlFor="feynman-text">
            {attempts.length === 0 ? 'La tua spiegazione' : 'Nuova versione della spiegazione'}
          </label>
          <textarea
            id="feynman-text"
            rows={10}
            maxLength={MAX_CHARS}
            value={text}
            onChange={(e) => setText(e.target.value)}
            disabled={busy}
            placeholder="Scrivi con parole tue cosa significa, come funziona e perché è importante…"
          />
          <div className="feynman-form-footer">
            <span className="muted">{text.length}/{MAX_CHARS}</span>
            <button type="submit" disabled={busy || text.trim().length === 0}>
              {busy ? 'Valutazione in corso…' : 'Valuta spiegazione'}
            </button>
          </div>
          {busy && <p className="muted">Il modello locale può impiegare fino a un minuto.</p>}
        </form>
      )}

      {last && <EvaluationView attempt={last} />}

      {previous.length > 0 && (
        <section className="feynman-history">
          <h2>Tentativi precedenti</h2>
          <ul className="catalog-list">
            {previous.map((a) => (
              <li key={a.id}>
                <details>
                  <summary>
                    Tentativo {a.sortOrder} · <span className={`feynman-score small ${a.passed ? 'passed' : ''}`}>{a.score}/100</span>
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
