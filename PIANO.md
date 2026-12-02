# CODE GYM — Piano di realizzazione

Legenda: `[x]` completato, `[ ]` da fare.
Aggiornare questo file al completamento di ogni step.

## Decisioni prese

- [x] Architettura client-server: tutto sull'host, secondo PC via LAN
- [x] Host: macOS M4, 16 GB RAM
- [x] Spring Boot **nativo** sull'host (non containerizzato)
- [x] PostgreSQL e Nginx in Docker Compose; Ollama nativo
- [x] Login minimo a utente singolo
- [x] Note di memoria del coach: scrittura automatica (senza approvazione)
- [x] Java 21 per backend e sandbox
- [x] Test degli esercizi: input da tastiera e output atteso (JUnit rimandato)

## Fase 0 — Scaffolding

- [x] Struttura del progetto (backend, frontend, infra)
- [x] Docker Compose con PostgreSQL e Nginx
- [x] Nginx: frontend statico e reverse proxy `/api`
- [x] Spring Boot con Flyway e migrazione di base
- [x] Login utente singolo con sessione e protezione CSRF
- [x] Frontend Vite/React con pagina di login e stato del sistema
- [x] Verifica: accesso dall'IP di rete; solo la porta 80 esposta sulla LAN
- [x] README con istruzioni di avvio
- [ ] Rimuovere `/Users` dalla condivisione file di Docker Desktop
- [x] Inizializzare il repository Git e primo commit

## Fase 1 — Catalogo

- [x] Migrazione: tabelle `subject`, `module`, `topic`, `lesson`
- [x] Optimistic locking (campo `version`) sulle entità modificabili
- [x] API REST CRUD per materie, moduli, argomenti, lezioni
- [x] Validazione input ed error handling comune (incluso 409 sui conflitti)
- [x] Frontend: navigazione Materia → Modulo → Argomento → Lezione
- [x] Frontend: visualizzazione lezioni in Markdown
- [x] Frontend: creazione e modifica dei contenuti
- [x] Verifica: contenuti creati da un PC e visibili dall'altro

## Fase 2 — Sandbox ed esercizi

- [ ] Migrazione: `exercise`, `test_case`, `submission`
- [ ] Immagine Docker della sandbox (Java 21, utente non-root)
- [ ] Interfaccia `CodeExecutor` e implementazione Docker
- [ ] Restrizioni: niente rete, filesystem in sola lettura, tmpfs `noexec`, `cap-drop ALL`, `no-new-privileges`
- [ ] Limiti: CPU, memoria, `--pids-limit`, `-Xmx`, timeout duro, troncamento output
- [ ] Coda con massimo 2 esecuzioni simultanee
- [ ] Flusso: compilazione, esecuzione dei test case, confronto output, salvataggio submission
- [ ] API esercizi ed esecuzione
- [ ] Frontend: editor Monaco con Java
- [ ] Frontend: esecuzione, output ed esito dei test
- [ ] Autosave della bozza sul server
- [ ] Test di sicurezza: rete, loop infinito, fork bomb, memoria, output enorme, scrittura su disco

## Fase 3 — Progressi e Dashboard

- [ ] Migrazione: `topic_progress`
- [ ] Logica degli stati (NOT_STARTED / STUDYING / PRACTICED / MASTERED) con regole deterministiche
- [ ] API progressi e statistiche
- [ ] Dashboard: avanzamento, ultimi argomenti, esercizi in sospeso, ripassi Feynman
- [ ] Sostituire la pagina provvisoria "Stato del sistema"

## Fase 4 — Metodo Feynman

- [ ] Migrazione: `feynman_session`
- [ ] Client Ollama (`RestClient`) con output JSON strutturato
- [ ] Valutazione: punteggio, concetti corretti, lacune, errori concettuali, domande di approfondimento
- [ ] API sessioni Feynman con iterazione
- [ ] Frontend: spiegazione, feedback, risposte alle domande
- [ ] `MASTERED` solo con conferma dell'utente o regole deterministiche

## Fase 5 — AI Learning Coach

- [ ] Confronto di 2–3 modelli (tool calling, domande socratiche, valutazione Feynman)
- [ ] Migrazione: `coach_conversation`, `coach_message`, `learner_memory`
- [ ] Prompt di sistema socratico e composizione del contesto
- [ ] Loop di tool calling con massimo N iterazioni
- [ ] Tool di lettura: `getLesson`, `getExercise`, `getLastSubmissions`, `getTopicProgress`, `getFeynmanHistory`, `getLearnerMemory`
- [ ] Memoria a lungo termine: scrittura automatica delle note del coach
- [ ] Frontend: pannello chat contestuale con streaming
- [ ] Finestra di contesto circa 8k token

## Fase 6 — Proposte AI e approvazione

- [ ] Migrazione: `ai_proposal`
- [ ] Tool di proposta: `proposeExercise`, `proposeLessonEdit`, `proposeProgressUpdate`
- [ ] Il coach non ha nessun tool che scriva direttamente su contenuti o progressi
- [ ] API di approvazione e rifiuto (esecuzione tramite i servizi CRUD normali)
- [ ] Frontend: coda delle proposte con approva/rifiuta
- [ ] Verifica: nessuna modifica senza approvazione

## Note

- La sandbox viene prima dell'AI: è il componente più rischioso.
- Nessuna funzionalità fuori dall'MVP (niente WebSocket/SSE per la sincronizzazione, niente database vettoriale).
