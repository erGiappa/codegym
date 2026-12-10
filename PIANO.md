# CODE GYM — Piano di realizzazione

Legenda: `[x]` completato, `[ ]` da fare.
Aggiornare questo file al completamento di ogni step.

## Decisioni prese

- [x] Architettura client-server: tutto sull'host, secondo PC via LAN
- [x] Host: macOS M4, 16 GB RAM
- [x] Spring Boot **nativo** sull'host (non containerizzato)
- [x] PostgreSQL e Nginx in Docker Compose; Ollama nativo
- [x] Login con due account: admin (crea e modifica i contenuti) e studente (esegue esercizi, usa Feynman e coach, sola lettura dei contenuti); le restrizioni sono nel backend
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
- [x] Rimuovere `/Users` dalla condivisione file di Docker Desktop
- [x] Inizializzare il repository Git e primo commit

## Fase 1 — Catalogo

- [x] Migrazione: tabelle `subject`, `module`, `topic`, `lesson`
- [x] Optimistic locking (campo `version`) sulle entità modificabili
- [x] API REST CRUD per materie, moduli, argomenti, lezioni
- [x] Validazione input ed error handling comune (incluso 409 sui conflitti)
- [x] Frontend: navigazione Materia → Modulo → Argomento → Lezione
- [x] Frontend: visualizzazione lezioni in Markdown
- [x] Frontend: creazione e modifica dei contenuti
- [ ] Verifica: contenuti creati da un PC e visibili dall'altro

## Fase 2 — Sandbox ed esercizi

- [x] Migrazione: `exercise`, `test_case`, `submission`
- [x] Immagine Docker della sandbox (Java 21, utente non-root)
- [x] Interfaccia `CodeExecutor` e implementazione Docker
- [x] Restrizioni: niente rete, filesystem in sola lettura, tmpfs `noexec`, `cap-drop ALL`, `no-new-privileges`
- [x] Limiti: CPU, memoria, `--pids-limit`, `-Xmx`, timeout duro, troncamento output
- [x] Coda con massimo 2 esecuzioni simultanee
- [x] Flusso: compilazione, esecuzione dei test case, confronto output, salvataggio submission
- [x] API esercizi ed esecuzione
- [x] Frontend: editor Monaco con Java
- [x] Frontend: esecuzione, output ed esito dei test
- [x] Autosave della bozza sul server
- [x] Test di sicurezza: rete, loop infinito, fork bomb, memoria, output enorme, scrittura su disco

## Fase 3 — Progressi e Dashboard

- [x] Migrazione: `topic_progress`
- [x] Logica degli stati (NOT_STARTED / STUDYING / PRACTICED / MASTERED) con regole deterministiche
- [x] API progressi e statistiche
- [x] Dashboard: avanzamento, ultimi argomenti, esercizi in sospeso, ripassi Feynman
- [x] Sostituire la pagina provvisoria "Stato del sistema"

## Fase 4 — Metodo Feynman

- [x] Migrazione: `feynman_session` (più `feynman_attempt` per lo storico delle iterazioni)
- [x] Client Ollama (`RestClient`) con output JSON strutturato
- [x] Valutazione: punteggio, concetti corretti, lacune, errori concettuali, domande di approfondimento
- [x] API sessioni Feynman con iterazione
- [x] Frontend: spiegazione, feedback, risposte alle domande
- [x] `MASTERED` solo con conferma dell'utente o regole deterministiche (regola: studiato + esercizi tutti superati + sessione Feynman superata con punteggio ≥ 80)

## Fase 5 — AI Learning Coach

- [x] Confronto di 2–3 modelli (tool calling, domande socratiche, valutazione Feynman)
- [x] Migrazione: `coach_conversation`, `coach_message`, `learner_memory`
- [x] Prompt di sistema socratico e composizione del contesto
- [x] Loop di tool calling con massimo N iterazioni
- [x] Tool di lettura: `getLesson`, `getExercise`, `getLastSubmissions`, `getTopicProgress`, `getFeynmanHistory`, `getLearnerMemory`
- [x] Memoria a lungo termine: scrittura automatica delle note del coach
- [x] Frontend: pannello chat contestuale con streaming
- [x] Finestra di contesto circa 8k token

## Fase 6 — Proposte AI e approvazione

- [x] Migrazione: `ai_proposal` (più colonna `mastered_confirmed` su `topic_progress`)
- [x] Tool di proposta: `proposeExercise`, `proposeLessonEdit`, `proposeProgressUpdate` (max 2 per risposta, legati all'argomento del turno)
- [x] Il coach non ha nessun tool che scriva direttamente su contenuti o progressi
- [x] API di approvazione e rifiuto (esecuzione tramite i servizi CRUD normali)
- [x] Frontend: coda delle proposte con approva/rifiuta
- [x] Verifica: nessuna modifica senza approvazione
- [x] Studente bloccato sulla coda (403); approvazione su lezione cambiata → 409 senza sovrascrivere; doppia approvazione → 409
- [ ] Verifica visiva della coda nel browser (non ancora fatta)
- [ ] Rifiuto/approvazione con più decisioni concorrenti (non testato)

## Modifiche trasversali

- [x] Ruoli `ADMIN` e `STUDENT` con credenziali in `.env` (account studente facoltativo)
- [x] Backend: API di creazione, modifica ed eliminazione di materie, moduli, argomenti, lezioni ed esercizi riservate all'admin (403 per lo studente)
- [x] `/api/auth/me` restituisce username e ruolo
- [x] Frontend: pulsanti di modifica ed eliminazione, e creazione di materie ed esercizi, visibili solo all'admin
- [x] Verifica permessi via API (admin e studente, con id inesistenti e body non validi)
- [x] README: sezione Account e istruzioni di configurazione aggiornate
- [ ] Impostare `CODEGYM_STUDENT_PASSWORD` in `.env` e riavviare il backend
- [ ] Verifica end-to-end dal PC dello studente (accesso, esecuzione esercizi, coach)

## Note

- La sandbox viene prima dell'AI: è il componente più rischioso.
- Nessuna funzionalità fuori dall'MVP (niente WebSocket/SSE per la sincronizzazione, niente database vettoriale).
