import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import Markdown from 'react-markdown';
import { apiRequest } from '../api/client.js';
import Breadcrumb from '../catalog/Breadcrumb.jsx';
import ItemForm from '../catalog/ItemForm.jsx';
import { itemPath } from '../catalog/kinds.js';
import { useCatalogItem } from '../catalog/useCatalogItem.js';
import CoachPanel from '../coach/CoachPanel.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

/** Lezione: testo in Markdown (renderizzato senza HTML grezzo) con modifica ed eliminazione. */
export default function LessonPage() {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const { id } = useParams();
  const navigate = useNavigate();
  const { item, setItem, error, reload } = useCatalogItem('lesson', id);
  const [editing, setEditing] = useState(false);
  const [actionError, setActionError] = useState(null);
  const topicId = item?.parentId;

  // Aprire una lezione registra lo studio dell'argomento (idempotente, errori non bloccanti).
  useEffect(() => {
    if (!topicId) return;
    apiRequest(`/topics/${topicId}/progress/studied`, { method: 'PUT' })
      .catch((e) => console.warn('Progresso non registrato:', e.message));
  }, [id, topicId]);

  if (error) return <section className="page-message error" role="alert"><p>{error}</p><Link to="/">Torna alle materie</Link></section>;
  if (!item) return <p className="centered" role="status">Caricamento…</p>;

  const save = async (values) => {
    setItem(await apiRequest(`/lessons/${id}`, { method: 'PUT', body: { ...values, version: item.version } }));
    setEditing(false);
  };

  const remove = async () => {
    if (!window.confirm(`Eliminare la lezione "${item.title}"?`)) return;
    try {
      await apiRequest(`/lessons/${id}`, { method: 'DELETE' });
      const parent = item.breadcrumb.at(-1);
      navigate(itemPath(parent.kind, parent.id));
    } catch (e) {
      setActionError(e.message);
    }
  };

  return (
    <section className="reading-page">
      <Breadcrumb crumbs={item.breadcrumb} current={item.title} />
      {editing ? (
        <ItemForm kind="lesson" initial={item} submitLabel="Salva" onSubmit={save} onCancel={() => setEditing(false)} onReload={async () => { await reload(); setEditing(false); }} />
      ) : (
        <>
          <header className="page-heading">
            <div className="page-title">
              <p className="eyebrow">Lezione</p>
              <h1>{item.title}</h1>
            </div>
            {isAdmin && (
              <div className="actions">
                <button type="button" className="secondary" onClick={() => setEditing(true)}>Modifica</button>
                <button type="button" className="danger" onClick={remove}>Elimina</button>
              </div>
            )}
          </header>
          {actionError && <p className="page-message error" role="alert">{actionError}</p>}
          {isAdmin && <p className="muted small">Modalità admin: aprire la lezione non segna lo studio dell'argomento.</p>}
          {item.content ? (
            <article className="markdown lesson-content"><Markdown>{item.content}</Markdown></article>
          ) : (
            <p className="empty-note">Questa lezione non ha ancora contenuto.</p>
          )}
          {topicId && <CoachPanel topicId={topicId} lessonId={Number(id)} />}
        </>
      )}
    </section>
  );
}
