/** Esito di un tentativo: punteggio e, per ogni categoria, cosa è emerso dalla valutazione. */
export default function EvaluationView({ attempt }) {
  const { evaluation } = attempt;

  return (
    <div className="feynman-evaluation">
      <p className="feynman-score-line">
        <span className={`feynman-score ${attempt.passed ? 'passed' : ''}`}>{attempt.score}/100</span>
        <span className="muted">{attempt.passed ? 'Spiegazione superata' : 'Non ancora superata'}</span>
      </p>

      <Block title="Concetti spiegati bene" items={evaluation.correctConcepts} />
      <Block title="Lacune" items={evaluation.gaps} />

      {evaluation.conceptualErrors.length > 0 && (
        <div className="feynman-block">
          <h3>Errori concettuali</h3>
          <ul>
            {evaluation.conceptualErrors.map((e, i) => (
              <li key={i}>
                <span className="muted">Hai detto:</span> {e.statement}
                <br />
                <span className="muted">Corretto:</span> {e.correction}
              </li>
            ))}
          </ul>
        </div>
      )}

      {!attempt.passed && evaluation.followUpQuestions.length > 0 && (
        <div className="feynman-block">
          <h3>Domande per approfondire</h3>
          <ul>
            {evaluation.followUpQuestions.map((q, i) => <li key={i}>{q}</li>)}
          </ul>
          <p className="muted">Rispondi a queste domande nella prossima versione della spiegazione.</p>
        </div>
      )}
    </div>
  );
}

function Block({ title, items }) {
  if (items.length === 0) return null;
  return (
    <div className="feynman-block">
      <h3>{title}</h3>
      <ul>
        {items.map((item, i) => <li key={i}>{item}</li>)}
      </ul>
    </div>
  );
}
