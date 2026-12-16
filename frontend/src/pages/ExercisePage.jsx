import { useEffect, useRef, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import Markdown from 'react-markdown';
import { apiRequest } from '../api/client.js';
import Breadcrumb from '../catalog/Breadcrumb.jsx';
import CodeEditor from '../exercise/CodeEditor.jsx';
import CoachPanel from '../coach/CoachPanel.jsx';
import ExerciseForm from '../exercise/ExerciseForm.jsx';
import { itemPath } from '../catalog/kinds.js';
import { useAuth } from '../auth/AuthContext.jsx';

const DRAFT_DELAY_MS = 1500;

const STATUS_LABEL = {
  PASSED: 'Tutti i test superati',
  FAILED: 'Alcuni test non superati',
  COMPILE_ERROR: 'Errore di compilazione',
};
const CASE_LABEL = {
  PASSED: 'Superato',
  WRONG_OUTPUT: 'Output diverso',
  TIMEOUT: 'Tempo scaduto',
  RUNTIME_ERROR: 'Errore a runtime',
  OUTPUT_TOO_LONG: 'Output troppo lungo',
};

/** Esercizio: consegna, editor Java con bozza autosalvata, esecuzione dei test e modifica. */
export default function ExercisePage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const { id } = useParams();
  const navigate = useNavigate();
  const [exercise, setExercise] = useState(null);
  const [loadError, setLoadError] = useState(null);
  const [editing, setEditing] = useState(false);
  const [resetting, setResetting] = useState(false);
  const [saveState, setSaveState] = useState('saved');
  const [result, setResult] = useState(null);
  const [runError, setRunError] = useState(null);
  const [running, setRunning] = useState(false);
  const [actionError, setActionError] = useState(null);

  const codeRef = useRef('');
  const timerRef = useRef(null);
  const [editorKey, setEditorKey] = useState(0);

  const load = async () => {
    try {
      const ex = await apiRequest(`/exercises/${id}`);
      codeRef.current = ex.draftCode ?? ex.starterCode;
      setExercise(ex);
      setEditorKey((k) => k + 1);
      setSaveState('saved');
    } catch (e) {
      setLoadError(e.message);
    }
  };

  useEffect(() => {
    setExercise(null);
    setResult(null);
    setRunError(null);
    load();
    return () => clearTimeout(timerRef.current);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [id]);

  const persistDraft = async () => {
    setSaveState('saving');
    try {
      await apiRequest(`/exercises/${id}/draft`, { method: 'PUT', body: { code: codeRef.current } });
      setSaveState('saved');
    } catch {
      setSaveState('error');
    }
  };

  const onCodeChange = (value) => {
    codeRef.current = value;
    setSaveState('pending');
    clearTimeout(timerRef.current);
    timerRef.current = setTimeout(persistDraft, DRAFT_DELAY_MS);
  };

  const run = async () => {
    clearTimeout(timerRef.current);
    setRunning(true);
    setRunError(null);
    setResult(null);
    try {
      await persistDraft();
      setResult(await apiRequest(`/exercises/${id}/runs`, { method: 'POST', body: { code: codeRef.current } }));
    } catch (e) {
      setRunError(e.message);
    } finally {
      setRunning(false);
    }
  };

  const resetToStarter = () => {
    if (!window.confirm('Sostituire il codice attuale con quello iniziale?')) return;
    codeRef.current = exercise.starterCode;
    setEditorKey((k) => k + 1);
    onCodeChange(exercise.starterCode);
  };

  const resetHistory = async () => {
    const confirmed = window.confirm(
      'Azzerare questo esercizio? Verranno cancellate la bozza e tutte le esecuzioni salvate; il codice iniziale non verrà modificato.',
    );
    if (!confirmed) return;

    clearTimeout(timerRef.current);
    setResetting(true);
    setActionError(null);
    try {
      await apiRequest(`/exercises/${id}/reset`, { method: 'POST' });
      const ex = await apiRequest(`/exercises/${id}`);
      codeRef.current = ex.draftCode ?? ex.starterCode;
      setExercise(ex);
      setEditorKey((key) => key + 1);
      setSaveState('saved');
      setResult(null);
      setRunError(null);
    } catch (e) {
      setActionError(e.message);
    } finally {
      setResetting(false);
    }
  };

  const save = async (values) => {
    setExercise(await apiRequest(`/exercises/${id}`, { method: 'PUT', body: values }));
    setEditing(false);
  };

  const remove = async () => {
    if (!window.confirm(`Eliminare l'esercizio "${exercise.title}"? Verranno eliminate anche le sue bozze e le esecuzioni.`)) return;
    try {
      await apiRequest(`/exercises/${id}`, { method: 'DELETE' });
      const parent = exercise.breadcrumb.at(-1);
      navigate(itemPath(parent.kind, parent.id));
    } catch (e) {
      setActionError(e.message);
    }
  };

  if (loadError) return <section className="page-message error" role="alert"><p>{loadError}</p><Link to="/">Torna alle materie</Link></section>;
  if (!exercise) return <p className="centered" role="status">Caricamento…</p>;

  if (editing) {
    return (
      <section className="exercise-page">
        <Breadcrumb crumbs={exercise.breadcrumb} current={exercise.title} />
        <h1>Modifica esercizio</h1>
        <ExerciseForm
          initial={exercise}
          submitLabel="Salva"
          onSubmit={save}
          onCancel={() => setEditing(false)}
        />
      </section>
    );
  }

  return (
    <section className="exercise-page">
      <Breadcrumb crumbs={exercise.breadcrumb} current={exercise.title} />
      <header className="page-heading">
        <div className="page-title">
          <p className="eyebrow">Esercizio Java</p>
          <h1>{exercise.title}</h1>
        </div>
        {isAdmin && (
          <div className="actions">
            <button type="button" className="secondary" onClick={() => setEditing(true)}>Modifica</button>
            <button type="button" className="danger" onClick={remove}>Elimina</button>
          </div>
        )}
      </header>
      {actionError && <p className="page-message error" role="alert">{actionError}</p>}
      {exercise.statement && <div className="markdown exercise-statement"><Markdown>{exercise.statement}</Markdown></div>}

      <section className="editor-workspace" aria-label="Ambiente di programmazione">
        <div className="editor-toolbar">
          <div className="editor-label">
            <span className="eyebrow">Il tuo spazio di lavoro</span>
            {isAdmin && <span className="muted small">Modalità admin: le prove non vengono salvate e non modificano i progressi.</span>}
            <span className={`save-state ${saveState}`} role="status">
              {{ saved: 'Bozza salvata', pending: 'Modifiche non ancora salvate…', saving: 'Salvataggio…', error: 'Salvataggio non riuscito' }[saveState]}
            </span>
          </div>
          <div className="actions">
            <button type="button" className="secondary" onClick={resetToStarter}>Codice iniziale</button>
            {!isAdmin && (
              <button
                type="button"
                className="danger"
                onClick={resetHistory}
                disabled={running || resetting || saveState === 'pending' || saveState === 'saving'}
              >
                {resetting ? 'Reset…' : 'Azzera esercizio'}
              </button>
            )}
            <button type="button" onClick={run} disabled={running || resetting}>
              {running ? 'Esecuzione…' : 'Esegui test'}
            </button>
          </div>
        </div>
        <CodeEditor key={editorKey} initialValue={codeRef.current} onChange={onCodeChange} />
      </section>

      {runError && <p className="page-message error" role="alert">{runError}</p>}
      {result && <ResultPanel result={result} />}
      <CoachPanel topicId={exercise.topicId} exerciseId={Number(id)} />
    </section>
  );
}

function ResultPanel({ result }) {
  return (
    <div className="result">
      <p className={`result-banner ${result.status}`} role="status">
        <strong>{STATUS_LABEL[result.status]}</strong>
        {result.status !== 'COMPILE_ERROR' && <span> — {result.passed}/{result.total} test</span>}
      </p>
      {result.compileOutput && <pre className="output error-output">{result.compileOutput}</pre>}
      {result.cases.map((c) => (
        <details key={c.position} open={c.status !== 'PASSED'} className={`case ${c.status}`}>
          <summary>Test {c.position}: {CASE_LABEL[c.status]}</summary>
          <div className="case-grid">
            <div><h4>Input</h4><pre className="output">{c.stdin || '(vuoto)'}</pre></div>
            <div><h4>Atteso</h4><pre className="output">{c.expectedOutput || '(vuoto)'}</pre></div>
            <div><h4>Ottenuto</h4><pre className="output">{c.actualOutput || '(nessun output)'}</pre></div>
          </div>
          {c.truncated && <p className="muted small">L'output è stato troncato.</p>}
        </details>
      ))}
    </div>
  );
}
