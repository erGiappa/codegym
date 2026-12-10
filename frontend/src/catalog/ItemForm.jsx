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
      <label htmlFor="item-title">Titolo</label>
      <input
        id="item-title"
        value={title}
        onChange={(e) => setTitle(e.target.value)}
        maxLength={200}
        autoFocus
        required
        aria-invalid={Boolean(titleError)}
        aria-describedby={titleError ? 'item-title-error' : undefined}
      />
      <div className="field-error">
        {titleError && <span id="item-title-error" className="error">{titleError}</span>}
      </div>
      <label htmlFor="item-text">{isLesson ? 'Testo (Markdown)' : 'Descrizione'}</label>
      <textarea
        id="item-text"
        value={text}
        onChange={(e) => setText(e.target.value)}
        rows={isLesson ? 18 : 3}
        className={isLesson ? 'mono' : undefined}
        aria-invalid={Boolean(textError)}
        aria-describedby={textError ? 'item-text-error' : undefined}
      />
      <div className="field-error">
        {textError && <span id="item-text-error" className="error">{textError}</span>}
      </div>
      {error && !titleError && !textError && <p className="page-message error" role="alert">{error.message}</p>}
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
