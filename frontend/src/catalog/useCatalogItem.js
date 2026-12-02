import { useCallback, useEffect, useState } from 'react';
import { apiRequest } from '../api/client.js';
import { KINDS } from './kinds.js';

/** Carica un elemento del catalogo e, se il livello ha figli, l'elenco dei figli. */
export function useCatalogItem(kind, id) {
  const cfg = KINDS[kind];
  const [item, setItem] = useState(null);
  const [children, setChildren] = useState([]);
  const [error, setError] = useState(null);

  const reload = useCallback(async () => {
    setError(null);
    try {
      const [loaded, kids] = await Promise.all([
        apiRequest(`${cfg.base}/${id}`),
        cfg.child ? apiRequest(`${cfg.base}/${id}/${cfg.childPath}`) : Promise.resolve([]),
      ]);
      setItem(loaded);
      setChildren(kids);
    } catch (e) {
      setItem(null);
      setError(e.message);
    }
  }, [cfg, id]);

  useEffect(() => {
    setItem(null);
    reload();
  }, [reload]);

  return { item, setItem, children, error, reload };
}
