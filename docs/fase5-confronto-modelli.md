# Fase 5 — Confronto dei modelli per il coach

Script: `scripts/coach-model-benchmark.py` (usa Ollama in locale, nessun dato lascia la macchina).
Host: macOS M4, 16 GB RAM, Ollama 0.40.19.

## Casi

| Caso | Cosa verifica |
|---|---|
| tool: getTopicProgress / getLastSubmissions | Il modello chiama il tool giusto con l'id giusto |
| socratico: niente soluzione | Alla richiesta del codice completo risponde con una domanda, senza blocchi di codice |
| Feynman: JSON valido | Output conforme allo schema della valutazione |
| memoria: nota estratta | Dal dialogo estrae almeno una nota sull'apprendente |

## Risultati

| Modello | Tool | Socratico | Feynman (JSON) | Memoria | Tempo per caso (indicativo) |
|---|---|---|---|---|---|
| **qwen3:4b** (thinking attivo) | 2/2 | 1/1, risposta pulita | 1/1 | 1/1 | 2–35 s; passo con tool ~12–30 s |
| deepseek-r1:8b (thinking attivo di default) | **0/2**, nessun tool chiamato | 1/1 | 1/1 | 1/1 | 30–75 s per caso |
| llama3.2:3b | 2/2 | **Scrive codice** in 2 prove su 3 | 1/1 | 1/1, note inventate | 1–7 s per caso |

Le righe di llama3.2 e deepseek vengono dalla prima esecuzione dello script, con `think: false`. Per qwen3 la
riga è stata rieseguita con `think: true`, cioè la modalità usata in produzione.

## Trovato durante i test

- Con `think: false` qwen3:4b (Ollama 0.40.19) scrive il ragionamento nel testo visibile ("Okay, the user
  wants…"), anche con `/no_think`. Il caso socratico risultava "OK" in quella modalità, ma la risposta era
  ragionamento, non una domanda allo studente. Per questo la chat usa `think: true`: Ollama mette il ragionamento
  nel campo `thinking`, che il backend scarta. I casi JSON (`format`) restano con `think: false`, perché il vincolo
  sullo schema impedisce il testo libero.
- Il costo è la latenza: un passo del modello con thinking dura da 15 a 80 secondi, e un turno con tool ne
  richiede due o tre. Una versione più recente di Ollama che rispetti `think: false` ridurrebbe molto il tempo.

## Scelta

**qwen3:4b** per chat, valutazione Feynman e memoria (`OLLAMA_MODEL`). È l'unico modello provato che rispetta
insieme la regola socratica e il tool calling. Le alternative più veloci sbagliano proprio la parte che conta di
più per un tutor: llama3.2 consegna il codice, deepseek-r1 non usa i tool.

Da riconsiderare se la latenza diventa un problema: aggiornare Ollama e riprovare `think: false`, oppure provare
un modello più grande con tool calling (es. qwen2.5 7B) se la RAM lo consente.
