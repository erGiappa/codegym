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
cp .env.example .env            # poi modifica password e credenziali di login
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

## Sicurezza

- Docker Desktop → Settings → Resources → File sharing: rimuovi `/Users` e lascia solo le cartelle strettamente necessarie.
- Il file `.env` contiene segreti: non va mai committato.
