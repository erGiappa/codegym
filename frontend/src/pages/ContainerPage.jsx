import { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { apiRequest } from '../api/client.js';
import Breadcrumb from '../catalog/Breadcrumb.jsx';
import ItemForm from '../catalog/ItemForm.jsx';
import { itemPath, KINDS } from '../catalog/kinds.js';
import { useCatalogItem } from '../catalog/useCatalogItem.js';
import ExercisesSection from '../exercise/ExercisesSection.jsx';
import TopicProgress from '../progress/TopicProgress.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

/** Pagina di una materia, un modulo o un argomento: descrizione, modifica ed elenco dei figli. */
export default function ContainerPage({ kind }) {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const { id } = useParams();
  const navigate = useNavigate();
  const cfg = KINDS[kind];
  const childCfg = KINDS[cfg.child];
  const { item, setItem, children, error, reload } = useCatalogItem(kind, id);
  const [mode, setMode] = useState(null); // 'edit' | 'create' | null
  const [actionError, setActionError] = useState(null);

  if (error) return <section className="page-message error" role="alert"><p>{error}</p><Link to="/">Torna alle materie</Link></section>;
  if (!item) return <p className="centered" role="status">Caricamento…</p>;

  const save = async (values) => {
    setItem(await apiRequest(`${cfg.base}/${id}`, { method: 'PUT', body: { ...values, version: item.version } }));
    setMode(null);
  };

  const createChild = async (values) => {
    await apiRequest(`${cfg.base}/${id}/${cfg.childPath}`, { method: 'POST', body: values });
    setMode(null);
    await reload();
  };

  const remove = async () => {
    const n = children.length;
    const extra = n ? `\nVerranno eliminati anche i contenuti sottostanti (${n} ${childCfg.plural.toLowerCase()} e relativi elementi).` : '';
    if (!window.confirm(`Eliminare "${item.title}"?${extra}`)) return;
    try {
      await apiRequest(`${cfg.base}/${id}`, { method: 'DELETE' });
      const parent = item.breadcrumb?.at(-1);
      navigate(parent ? itemPath(parent.kind, parent.id) : '/');
    } catch (e) {
      setActionError(e.message);
    }
  };

  return (
    <section className="catalog-page">
      <Breadcrumb crumbs={item.breadcrumb} current={item.title} />
      {mode === 'edit' ? (
        <ItemForm kind={kind} initial={item} submitLabel="Salva" onSubmit={save} onCancel={() => setMode(null)} onReload={async () => { await reload(); setMode(null); }} />
      ) : (
        <>
          <header className="page-heading">
            <div className="page-title">
              <p className="eyebrow">{cfg.label}</p>
              <h1>{item.title}</h1>
            </div>
            {isAdmin && (
              <div className="actions">
                <button type="button" className="secondary" onClick={() => setMode('edit')}>Modifica</button>
                <button type="button" className="danger" onClick={remove}>Elimina</button>
              </div>
            )}
          </header>
          {item.description && <p className="muted">{item.description}</p>}
          {kind === 'topic' && <TopicProgress topicId={id} />}
          {kind === 'topic' && (
            <Link className="feynman-link" to={`/topics/${id}/feynman`}>
              <span className="eyebrow">Metodo Feynman</span>
              <span>Prova a spiegare questo argomento con parole tue</span>
              <span aria-hidden="true">↗</span>
            </Link>
          )}
        </>
      )}
      {actionError && <p className="page-message error" role="alert">{actionError}</p>}

      <section className="catalog-children" aria-labelledby="children-heading">
        <div className="section-heading">
          <div>
            <p className="eyebrow">Nel percorso</p>
            <h2 id="children-heading">{childCfg.plural}</h2>
          </div>
        {isAdmin && mode !== 'create' && <button type="button" onClick={() => setMode('create')}>Nuovo {childCfg.label.toLowerCase()}</button>}
        </div>
      {mode === 'create' && (
        <ItemForm kind={cfg.child} submitLabel={`Crea ${childCfg.label.toLowerCase()}`} onSubmit={createChild} onCancel={() => setMode(null)} />
      )}
      {children.length === 0 && mode !== 'create' && <p className="empty-note">Nessun elemento ancora.</p>}
      <ul className={`catalog-list ${kind === 'topic' ? 'lesson-list' : 'catalog-list-linked'}`}>
        {children.map((c) => (
          <li key={c.id}>
            <Link to={itemPath(cfg.child, c.id)}>{c.title}<span aria-hidden="true">↗</span></Link>
            {c.description && <span className="muted">{c.description}</span>}
          </li>
        ))}
      </ul>
      {kind === 'topic' && <ExercisesSection topicId={id} />}
      </section>
    </section>
  );
}
