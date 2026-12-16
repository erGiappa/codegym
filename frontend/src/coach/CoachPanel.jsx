import { useEffect, useRef, useState } from 'react';
import Markdown from 'react-markdown';
import { apiRequest, apiStream } from '../api/client.js';

const PENDING_ID = 'pending';
const MAX_MESSAGE_LENGTH = 2000;
const DIRECT_HELP_REQUEST =
  'Mi sono bloccato. Spiegami direttamente il dubbio e il prossimo passaggio concreto, con un esempio se serve. Non farmi altre domande prima di avermi aiutato.';

/**
 * Pannello del coach, contestuale alla lezione o all'esercizio aperti. Le risposte arrivano in streaming.
 * Il modello locale può riflettere a lungo prima di rispondere: mentre attende si mostra il tempo trascorso.
 * Se la risposta fallisce il messaggio torna nel campo di testo, così si può rinviare senza riscriverlo.
 */
export default function CoachPanel({ topicId, lessonId, exerciseId }) {
  const [open, setOpen] = useState(false);
  const [messages, setMessages] = useState(null);
  const [text, setText] = useState('');
  const [busy, setBusy] = useState(false);
  const [elapsed, setElapsed] = useState(0);
  const [error, setError] = useState(null);
  const listRef = useRef(null);

  const reload = () => apiRequest(`/topics/${topicId}/coach/messages`).then(setMessages);

  useEffect(() => {
    if (!open) return;
    reload().catch((e) => setError(e.message));
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [open, topicId]);

  useEffect(() => {
    if (!busy) return undefined;
    const started = Date.now();
    const timer = setInterval(() => setElapsed(Math.round((Date.now() - started) / 1000)), 1000);
    return () => clearInterval(timer);
  }, [busy]);

  useEffect(() => {
    listRef.current?.scrollTo({ top: listRef.current.scrollHeight });
  }, [messages]);

  const send = async (event, message = text) => {
    event?.preventDefault();
    const content = message.trim();
    if (!content || busy) return;
    setBusy(true);
    setError(null);
    setElapsed(0);
    setText('');
    setMessages((prev) => [
      ...(prev ?? []),
      { id: `local-${Date.now()}`, role: 'USER', content },
      { id: PENDING_ID, role: 'ASSISTANT', content: '' },
    ]);

    let answer = '';
    try {
      await apiStream(`/topics/${topicId}/coach/messages`, { content, lessonId, exerciseId }, (ev) => {
        if (ev.type === 'delta') {
          answer += ev.text;
          setMessages((prev) => prev.map((m) => (m.id === PENDING_ID ? { ...m, content: answer } : m)));
        } else if (ev.type === 'error') {
          throw new Error(ev.text);
        }
      });
      await reload(); // gli id e lo stato salvato arrivano dal server
    } catch (e) {
      setError(e.message);
      setText(content);
      await reload().catch(() => {});
    } finally {
      setBusy(false);
    }
  };

  const askForDirectHelp = () => {
    const question = text.trim();
    const remainingLength = MAX_MESSAGE_LENGTH - DIRECT_HELP_REQUEST.length - 2;
    const message = question
      ? `${question.slice(0, remainingLength)}\n\n${DIRECT_HELP_REQUEST}`
      : DIRECT_HELP_REQUEST;
    send(null, message);
  };

  const newConversation = async () => {
    setError(null);
    try {
      await apiRequest(`/topics/${topicId}/coach/messages`, { method: 'DELETE' });
      setMessages([]);
    } catch (e) {
      setError(e.message);
    }
  };

  return (
    <section className="coach" aria-label="Coach di studio">
      <div className="coach-head">
        <button type="button" className="secondary" onClick={() => setOpen((o) => !o)} aria-expanded={open}>
          {open ? 'Chiudi il coach' : 'Chiedi al coach'}
        </button>
        {open && messages?.length > 0 && (
          <button type="button" className="link-button" onClick={newConversation} disabled={busy}>
            Nuova conversazione
          </button>
        )}
      </div>

      {open && (
        <div className="coach-panel">
          <p className="muted small">
            Il coach di solito ti guida con domande. Se ti blocchi, usa “Sono bloccato” per ricevere una spiegazione
            diretta e un prossimo passo concreto. Può usare i tuoi progressi e le ultime esecuzioni.
          </p>
          <div className="coach-messages" ref={listRef} role="log" aria-live="polite" aria-relevant="additions text">
            {messages === null && !error && <p className="muted">Caricamento…</p>}
            {messages?.length === 0 && <p className="muted">Nessuna domanda ancora.</p>}
            {messages?.map((m) => (
              <div key={m.id} className={`coach-message ${m.role === 'USER' ? 'user' : 'assistant'}`}>
                {m.role === 'USER' && <p>{m.content}</p>}
                {m.role !== 'USER' && m.content && <div className="markdown"><Markdown>{m.content}</Markdown></div>}
                {m.role !== 'USER' && !m.content && <p className="muted">Il coach sta riflettendo… {elapsed}s</p>}
              </div>
            ))}
          </div>
          {error && <p className="page-message error" role="alert">{error}</p>}
          <form className="coach-form" onSubmit={send}>
            <label className="visually-hidden" htmlFor="coach-message">Scrivi una domanda al coach</label>
            <textarea
              id="coach-message"
              rows={3}
              maxLength={MAX_MESSAGE_LENGTH}
              value={text}
              onChange={(e) => setText(e.target.value)}
              onKeyDown={(e) => {
                if (e.key === 'Enter' && (e.metaKey || e.ctrlKey)) send(e);
              }}
              disabled={busy}
              placeholder="Cosa hai provato? Dove ti blocchi? (Cmd/Ctrl+Invio per inviare)"
            />
            <div className="coach-form-actions">
              <button
                type="button"
                className="secondary"
                onClick={askForDirectHelp}
                disabled={busy}
              >
                Sono bloccato
              </button>
              <button type="submit" disabled={busy || text.trim().length === 0}>
                {busy ? 'In attesa…' : 'Invia'}
              </button>
            </div>
          </form>
        </div>
      )}
    </section>
  );
}
