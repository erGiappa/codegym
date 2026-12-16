# CODE GYM

Piattaforma personale per imparare a programmare: teoria, esercizi Java in sandbox, metodo Feynman e AI Learning Coach.

## Architettura

```
Browser (qualsiasi PC della LAN)
        │  http://<ip-host>
        ▼
Nginx (Docker, porta 80) ── frontend statico (React/Vite build)
        │  /api/*
        ▼
Spring Boot (nativo, 127.0.0.1:8080)
        ├── PostgreSQL (Docker, 127.0.0.1:5432)
        └── Ollama     (nativo, 127.0.0.1:11434)
```

Solo Nginx è raggiungibile dalla LAN. Backend, database e Ollama ascoltano esclusivamente su localhost.

## Requisiti (host)

- Java 21, Maven
- Node.js
- Docker Desktop (Settings → Resources: memoria ~4 GB)
- Ollama

## Primo avvio

```bash
cp .env.example .env            # poi imposta password e credenziali di admin e studente
cd frontend && npm install && npm run build && cd ..
docker compose up -d            # PostgreSQL + Nginx
cd backend && mvn spring-boot:run
```

Apri `http://localhost` sull'host oppure `http://<ip-host>` dall'altro PC
(su macOS l'IP si ottiene con `ipconfig getifaddr en0`).

## Sviluppo

- Frontend con hot reload: `cd frontend && npm run dev` → `http://localhost:5173` (proxy `/api` verso Spring Boot).
- Dopo modifiche al frontend, per renderle visibili via Nginx: `npm run build`.
- Lo schema del database è gestito solo da Flyway (`backend/src/main/resources/db/migration`).

## Catalogo (Fase 1)

Materia → Modulo → Argomento → Lezione (testo in Markdown), con CRUD completo da interfaccia.
Le modifiche usano l'optimistic locking: se due PC modificano lo stesso elemento, il secondo salvataggio
riceve un 409 e l'interfaccia propone di ricaricare la versione aggiornata.
Dopo aver cambiato il backend va riavviato (`mvn spring-boot:run`); Flyway applica da solo le nuove migrazioni.

## Sandbox degli esercizi (Fase 2)

Il codice degli esercizi gira in un container Docker usa-e-getta con immagine `codegym-sandbox:1`.
Va costruita una volta, e di nuovo dopo ogni modifica a `infra/sandbox/`:

```bash
docker build -t codegym-sandbox:1 infra/sandbox
```

Test di sicurezza della sandbox (backend avviato): `./infra/sandbox/security-check.sh`.

## Progressi e dashboard (Fase 3)

Ogni argomento ha uno stato calcolato da regole deterministiche (`ProgressRules`):

- **Da iniziare**: nessuna lezione aperta e nessun esercizio superato.
- **In studio**: almeno una lezione dell'argomento è stata aperta.
- **Praticato**: almeno un esercizio dell'argomento è stato superato.
- **Padroneggiato**: argomento studiato, tutti i suoi esercizi superati e una sessione Feynman superata.

Aprire una lezione registra lo studio; eseguire un esercizio o crearlo/eliminarlo ricalcola lo stato.
La dashboard (pagina iniziale) mostra l'avanzamento, gli ultimi argomenti attivi, gli esercizi in sospeso
e i ripassi Feynman.

Lo studente può azzerare un singolo esercizio: vengono eliminate bozza e cronologia delle esecuzioni e il codice
iniziale viene ricaricato. Il reset ricalcola anche i progressi dell'argomento.

Dopo aver cambiato il backend va riavviato: Flyway applica la migrazione `V4__progress.sql`.

## Metodo Feynman (Fase 4)

Dalla pagina di un argomento, «Spiega con il metodo Feynman» apre una sessione: scrivi la spiegazione con parole
tue e il coach la confronta con le lezioni dell'argomento. La valutazione indica punteggio (0–100), concetti
spiegati bene, lacune, errori concettuali e domande di approfondimento. Puoi riscrivere la spiegazione tenendo
conto delle domande: ogni tentativo resta nello storico. Con almeno 80/100 la sessione è superata.

La valutazione usa un modello locale tramite Ollama (`OLLAMA_MODEL` in `.env`, di default `qwen3:4b`).
Il modello deve essere già scaricato (`ollama pull qwen3:4b`). Con più tentativi la valutazione può richiedere
fino a un minuto. Se Ollama non è in esecuzione l'interfaccia mostra l'errore e la spiegazione resta nel campo.

Limiti noti del modello locale: il punteggio può essere severo o indulgente e a volte segnala come errore una
riformulazione corretta. Le lezioni fanno da riferimento: un argomento senza contenuto non può essere valutato.

Lo studente può anche azzerare tutte le sessioni e le spiegazioni Feynman di un singolo argomento. Lo storico
viene cancellato e si apre una nuova sessione; i progressi sono ricalcolati di conseguenza.

### Proposte del coach

Il coach non modifica mai lezioni, esercizi o progressi. Quando lo studente chiede un esercizio o una correzione,
oppure quando ritiene che un argomento sia padroneggiato, crea una **proposta** in attesa. L'admin la trova nella
pagina «Proposte» (link nella barra in alto, visibile solo all'admin), la controlla e la approva o la rifiuta.

- Approvando, la modifica viene eseguita con gli stessi servizi delle modifiche manuali.
- Una proposta di modifica di lezione ricorda la versione della lezione al momento della proposta: se la lezione
  è cambiata nel frattempo, l'approvazione viene rifiutata (409) e nulla viene sovrascritto.
- Approvare «padroneggiato» fissa lo stato come `MASTERED` anche se le regole non lo prevedono. Non c'è ancora un
  modo per annullare questa conferma dall'interfaccia.
- Il coach può creare al massimo 2 proposte per risposta. Gli output attesi dei test proposti vanno sempre
  verificati prima di approvare: il modello locale può sbagliarli.

### Coach

Nelle lezioni e negli esercizi, «Chiedi al coach» apre una chat contestuale. Di norma il coach guida con domande;
se lo studente si blocca, il pulsante «Sono bloccato» chiede una spiegazione diretta e un prossimo passo concreto.
Se viene chiesta esplicitamente, il coach può anche spiegare la soluzione completa di un esercizio. Può leggere
(in sola lettura) la lezione, l'esercizio, le ultime esecuzioni, i progressi e le sessioni Feynman dell'argomento,
e tiene una memoria delle abitudini di studio (note scritte automaticamente, visibili via
`GET /api/topics/{id}/coach/memory`). «Nuova conversazione» ricomincia la chat senza cancellare la memoria.

Il coach usa lo stesso modello di `OLLAMA_MODEL`. Con `qwen3:4b` ogni passo del modello richiede di norma da 15 a
80 secondi su un M4 da 16 GB, perché il modello ragiona prima di rispondere (il ragionamento non viene mostrato).
Il confronto dei modelli e le ragioni della scelta sono in [docs/fase5-confronto-modelli.md](docs/fase5-confronto-modelli.md).

## Account

Ci sono due account, entrambi configurati in `.env`:

- **Admin** (`CODEGYM_USERNAME` / `CODEGYM_PASSWORD`): crea, modifica ed elimina materie, moduli, argomenti, lezioni ed esercizi.
- **Studente** (`CODEGYM_STUDENT_USERNAME` / `CODEGYM_STUDENT_PASSWORD`): legge i contenuti, esegue gli esercizi, salva le bozze e usa Feynman e il coach. Non può modificare i contenuti. Se `CODEGYM_STUDENT_PASSWORD` è vuota, l'account non viene creato.

Il blocco è applicato dal backend (risposta 403); l'interfaccia nasconde solo i pulsanti di modifica.

L'admin può aprire lezioni ed eseguire esercizi per controllarli, ma non modifica i progressi: aprire una lezione non segna lo studio e le prove non vengono salvate. Le stesse azioni dello studente, invece, avanzano lo stato dell'argomento.

## Sicurezza

- Docker Desktop → Settings → Resources → File sharing: rimuovi `/Users` e lascia solo le cartelle strettamente necessarie.
- Il file `.env` contiene segreti: non va mai committato.
