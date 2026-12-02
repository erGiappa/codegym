import { useEffect, useRef } from 'react';
import * as monaco from 'monaco-editor/editor/editor.api.js';
import * as javaLanguage from 'monaco-editor/languages/definitions/java/java.js';
import EditorWorker from 'monaco-editor/editor/editor.worker.js?worker';

// Solo Java: niente degli altri linguaggi (il bundle di Monaco sarebbe molto più grande).
monaco.languages.register({ id: 'java', extensions: ['.java'], aliases: ['Java', 'java'] });
monaco.languages.setLanguageConfiguration('java', javaLanguage.conf);
monaco.languages.setMonarchTokensProvider('java', javaLanguage.language);

// Monaco carica il proprio worker dal bundle (nessuna CDN esterna).
self.MonacoEnvironment = { getWorker: () => new EditorWorker() };

/** Editor Java. Monta una sola volta: per cambiare esercizio il genitore usa una `key` diversa. */
export default function CodeEditor({ initialValue, onChange }) {
  const container = useRef(null);
  const onChangeRef = useRef(onChange);

  useEffect(() => {
    onChangeRef.current = onChange;
  });

  useEffect(() => {
    const editor = monaco.editor.create(container.current, {
      value: initialValue,
      language: 'java',
      theme: 'vs-dark',
      automaticLayout: true,
      minimap: { enabled: false },
      fontSize: 14,
      tabSize: 4,
      scrollBeyondLastLine: false,
    });
    const sub = editor.onDidChangeModelContent(() => onChangeRef.current(editor.getValue()));
    return () => {
      sub.dispose();
      editor.dispose();
    };
    // Il valore iniziale viene letto una sola volta alla creazione dell'editor.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  return <div ref={container} className="code-editor" />;
}
