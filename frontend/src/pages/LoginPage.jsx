import { useState } from 'react';
import { useAuth } from '../auth/AuthContext.jsx';

export default function LoginPage() {
  const { login } = useAuth();
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      await login(username, password);
    } catch (e) {
      setError(e.status === 401 ? 'Credenziali non valide.' : 'Server non raggiungibile.');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="login-layout">
      <section className="login-story" aria-labelledby="login-story-heading">
        <div className="brand login-brand" aria-label="Code Gym">
          <span className="brand-mark" aria-hidden="true">cg</span>
          <span className="brand-name">code<span>gym</span></span>
        </div>
        <div className="login-story-copy">
          <p className="eyebrow">Imparare facendo</p>
          <h1 id="login-story-heading">Le idee diventano tue quando sai spiegarle.</h1>
          <p>Un posto tranquillo per studiare programmazione, mettere alla prova quello che hai imparato e fare progressi concreti.</p>
          <ol className="learning-steps">
            <li><span>01</span> Studia un concetto</li>
            <li><span>02</span> Scrivi codice, prova, correggi</li>
            <li><span>03</span> Spiegalo con parole tue</li>
          </ol>
        </div>
        <span className="login-footnote">Il percorso è tuo. Una lezione alla volta.</span>
      </section>

      <section className="login-panel" aria-labelledby="login-heading">
        <form className="login-card" onSubmit={handleSubmit}>
          <p className="eyebrow">Bentornato</p>
          <h2 id="login-heading">Accedi al tuo spazio</h2>
          <p className="login-prompt">Inserisci le credenziali per continuare il tuo percorso.</p>
          <label htmlFor="username">Utente</label>
          <input
            id="username"
            value={username}
            onChange={(e) => setUsername(e.target.value)}
            autoComplete="username"
            required
          />
          <label htmlFor="password">Password</label>
          <input
            id="password"
            type="password"
            value={password}
            onChange={(e) => setPassword(e.target.value)}
            autoComplete="current-password"
            required
          />
          {error && <p className="page-message error" role="alert">{error}</p>}
          <button type="submit" disabled={submitting}>
            {submitting ? 'Accesso…' : 'Accedi'}
            {!submitting && <span aria-hidden="true">→</span>}
          </button>
        </form>
      </section>
    </div>
  );
}
