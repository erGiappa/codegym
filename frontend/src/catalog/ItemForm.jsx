import { useState } from 'react';

/**
 * Form di creazione/modifica per tutti i livelli del catalogo.
 * Le lezioni hanno il testo Markdown (`content`), gli altri livelli una descrizione.
 * In caso di conflitto di versione (409) propone di ricaricare il contenuto aggiornato.
 */
export default function ItemForm({ kind, initial, submitLabel, onSubmit, onCancel, onReload }) {
  const isLesson = kind === 'lesson';
  const [title, setTitle] = useState(initial?.title ?? '');
  const [text, setText] = useState((isLesson ? initial?.content : initial?.description) ?? '');
  const [error, setError] = useState(null);
  const [saving, setSaving] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    setSaving(true);
    setError(null);
    try {
      await onSubmit(isLesson ? { title, content: text } : { title, description: text });
    } catch (err) {
      setError(err);
      setSaving(false);
    }
  };

  const titleError = error?.fieldErrors?.title;
  const textError = error?.fieldErrors?.[isLesson ? 'content' : 'description'];

  return (
    <form className="item-form" onSubmit={submit}>
      <label>
        Titolo
        <input value={title} onChange={(e) => setTitle(e.target.value)} maxLength={200} autoFocus required />
        {titleError && <span className="error">{titleError}</span>}
      </label>
      <label>
        {isLesson ? 'Testo (Markdown)' : 'Descrizione'}
        <textarea
          value={text}
          onChange={(e) => setText(e.target.value)}
          rows={isLesson ? 18 : 3}
          className={isLesson ? 'mono' : undefined}
        />
        {textError && <span className="error">{textError}</span>}
      </label>
      {error && !titleError && !textError && <p className="error">{error.message}</p>}
      <div className="actions">
        <button type="submit" disabled={saving}>{submitLabel}</button>
        <button type="button" className="secondary" onClick={onCancel}>Annulla</button>
        {error?.status === 409 && onReload && (
          <button type="button" className="secondary" onClick={onReload}>Ricarica la versione aggiornata</button>
        )}
      </div>
    </form>
  );
}
