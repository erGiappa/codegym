import { useEffect, useState } from 'react';
import { apiRequest } from '../api/client.js';
import { STATUS_LABEL } from './statuses.js';

/** Stato di un argomento con i conteggi degli esercizi, mostrato nella pagina dell'argomento. */
export default function TopicProgress({ topicId }) {
  const [progress, setProgress] = useState(null);

  useEffect(() => {
    let cancelled = false;
    apiRequest(`/topics/${topicId}/progress`)
      .then((p) => { if (!cancelled) setProgress(p); })
      .catch(() => { if (!cancelled) setProgress(null); });
    return () => { cancelled = true; };
  }, [topicId]);

  if (!progress) return null;

  return (
    <p className="topic-progress">
      <span className={`status-badge ${progress.status}`}>{STATUS_LABEL[progress.status]}</span>
      {progress.totalExercises > 0 && (
        <span className="muted"> {progress.solvedExercises}/{progress.totalExercises} esercizi superati</span>
      )}
    </p>
  );
}
