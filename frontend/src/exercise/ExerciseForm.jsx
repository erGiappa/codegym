import { useState } from 'react';

const MAX_TESTS = 20;

/** Creazione e modifica di un esercizio, con i suoi test case (stdin → output atteso). */
export default function ExerciseForm({ initial, submitLabel, onSubmit, onCancel }) {
  const [title, setTitle] = useState(initial?.title ?? '');
  const [statement, setStatement] = useState(initial?.statement ?? '');
  const [starterCode, setStarterCode] = useState(initial?.starterCode ?? 'public class Main {\n    public static void main(String[] args) {\n    }\n}\n');
  const [tests, setTests] = useState(
    initial?.tests?.length ? initial.tests : [{ stdin: '', expectedOutput: '' }],
  );
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  const updateTest = (index, field, value) =>
    setTests((list) => list.map((t, i) => (i === index ? { ...t, [field]: value } : t)));
  const removeTest = (index) => setTests((list) => list.filter((_, i) => i !== index));
  const addTest = () => setTests((list) => [...list, { stdin: '', expectedOutput: '' }]);

  const submit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await onSubmit({
        title,
        statement,
        starterCode,
        tests,
        version: initial?.version,
      });
    } catch (err) {
      setError(err);
      setSaving(false);
    }
  };

  const fe = error?.fieldErrors ?? {};

  return (
    <form className="item-form" onSubmit={submit}>
      <label>
        <span>Titolo</span>
        <input value={title} onChange={(e) => setTitle(e.target.value)} maxLength={200} required autoFocus />
        {fe.title && <span className="error">{fe.title}</span>}
      </label>
      <label>
        <span>Consegna (Markdown)</span>
        <textarea value={statement} onChange={(e) => setStatement(e.target.value)} rows={6} />
        {fe.statement && <span className="error">{fe.statement}</span>}
      </label>
      <label>
        <span>Codice iniziale (classe Main)</span>
        <textarea
          value={starterCode}
          onChange={(e) => setStarterCode(e.target.value)}
          rows={8}
          className="mono"
        />
        {fe.starterCode && <span className="error">{fe.starterCode}</span>}
      </label>

      <fieldset className="tests">
        <legend>Test case ({tests.length}/{MAX_TESTS})</legend>
        <p className="muted small">
          Il programma riceve lo <em>input</em> da tastiera e il suo output viene confrontato con quello atteso
          (fine riga e spazi finali non contano).
        </p>
        {tests.map((t, i) => (
          <div className="test-row" key={i}>
            <label>
              Input
              <textarea rows={2} className="mono" value={t.stdin} onChange={(e) => updateTest(i, 'stdin', e.target.value)} />
            </label>
            <label>
              Output atteso
              <textarea rows={2} className="mono" value={t.expectedOutput} onChange={(e) => updateTest(i, 'expectedOutput', e.target.value)} />
            </label>
            <button type="button" className="secondary" onClick={() => removeTest(i)} disabled={tests.length === 1}>
              Rimuovi
            </button>
          </div>
        ))}
        {fe.tests && <span className="error">{fe.tests}</span>}
        <button type="button" className="secondary" onClick={addTest} disabled={tests.length >= MAX_TESTS}>
          Aggiungi test
        </button>
      </fieldset>

      {error && !Object.keys(fe).length && <p className="page-message error" role="alert">{error.message}</p>}
      <div className="actions">
        <button type="submit" disabled={saving}>{submitLabel}</button>
        <button type="button" className="secondary" onClick={onCancel}>Annulla</button>
      </div>
    </form>
  );
}
