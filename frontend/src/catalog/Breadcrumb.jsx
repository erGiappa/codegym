import { Link } from 'react-router-dom';
import { itemPath, KINDS } from './kinds.js';

/** Catena di navigazione: Materie / Materia / Modulo / ... */
export default function Breadcrumb({ crumbs = [], current }) {
  return (
    <nav className="breadcrumb" aria-label="Percorso">
      <Link to="/">Materie</Link>
      {crumbs.map((c) => (
        <span key={`${c.kind}-${c.id}`}>
          <span className="sep" aria-hidden="true">/</span>
          <Link to={itemPath(c.kind, c.id)} title={KINDS[c.kind].label}>
            {c.title}
          </Link>
        </span>
      ))}
      {current && (
        <span>
          <span className="sep" aria-hidden="true">/</span>
          <span aria-current="page">{current}</span>
        </span>
      )}
    </nav>
  );
}
