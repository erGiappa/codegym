import { useEffect, useState } from 'react';
import { apiRequest } from '../api/client.js';

function StatusRow({ name, status }) {
  return (
    <li className="status-row">
      <span className={`status-dot ${status.up ? 'up' : 'down'}`} aria-hidden="true" />
      <strong>{name}</strong>
      <span className="status-detail">{status.detail}</span>
    </li>
  );
}

/** Pagina di verifica della Fase 0: mostra lo stato dei servizi dell'host. */
export default function SystemStatusPage() {
  const [status, setStatus] = useState(null);
  const [error, setError] = useState(null);

  const refresh = async () => {
    setError(null);
    try {
      setStatus(await apiRequest('/system/status'));
    } catch (e) {
      setError(e.message);
    }
  };

  useEffect(() => {
    refresh();
  }, []);

  return (
    <section className="card">
      <h1>Stato del sistema</h1>
      {error && <p className="error">{error}</p>}
      {status ? (
        <ul className="status-list">
          <StatusRow name="Backend" status={{ up: true, detail: 'Spring Boot raggiungibile' }} />
          <StatusRow name="Database" status={status.database} />
          <StatusRow name="AI" status={status.ollama} />
        </ul>
      ) : (
        !error && <p>Verifica in corso…</p>
      )}
      <button type="button" onClick={refresh}>
        Aggiorna
      </button>
    </section>
  );
}
