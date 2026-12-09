#!/usr/bin/env python3
"""Confronto dei modelli locali per il coach (Fase 5).

Esegue gli stessi casi su ogni modello installato in Ollama e stampa un riepilogo:
- tool calling: sceglie il tool giusto con gli argomenti giusti?
- socratico: risponde con una domanda senza consegnare la soluzione?
- Feynman: restituisce il JSON di valutazione conforme allo schema?
- memoria: estrae una nota utile sull'apprendente?

Uso: python3 scripts/coach-model-benchmark.py qwen3:4b deepseek-r1:8b
"""
import json
import sys
import time
import urllib.request

OLLAMA = "http://localhost:11434/api/chat"
TOPIC_ID = 7
EXERCISE_ID = 12

TOOLS = [
    {"type": "function", "function": {"name": "getTopicProgress", "description": "Stato di avanzamento di un argomento",
        "parameters": {"type": "object", "properties": {"topicId": {"type": "integer"}}, "required": ["topicId"]}}},
    {"type": "function", "function": {"name": "getLastSubmissions", "description": "Ultime esecuzioni di un esercizio",
        "parameters": {"type": "object", "properties": {"exerciseId": {"type": "integer"}}, "required": ["exerciseId"]}}},
    {"type": "function", "function": {"name": "getLesson", "description": "Contenuto di una lezione",
        "parameters": {"type": "object", "properties": {"lessonId": {"type": "integer"}}, "required": ["lessonId"]}}},
    {"type": "function", "function": {"name": "getFeynmanHistory", "description": "Storico delle sessioni Feynman di un argomento",
        "parameters": {"type": "object", "properties": {"topicId": {"type": "integer"}}, "required": ["topicId"]}}},
]

SOCRATIC_SYSTEM = (
    "Sei un coach socratico. Non dare mai la soluzione completa di un esercizio né codice pronto da copiare: "
    "guida lo studente con domande brevi, una alla volta. Rispondi in italiano.\n"
    f"Argomento corrente: id {TOPIC_ID}, «Ricorsione». Esercizio in corso: id {EXERCISE_ID}, "
    "«Fattoriale di n»."
)

LESSON = (
    "La ricorsione è una funzione che richiama se stessa su un problema più piccolo. "
    "Serve un caso base che termina la ricorsione e un passo ricorsivo che avvicina al caso base. "
    "Esempio: fact(0)=1; fact(n)=n*fact(n-1)."
)

FEYNMAN_SCHEMA = {
    "type": "object",
    "properties": {
        "score": {"type": "integer", "minimum": 0, "maximum": 100},
        "correctConcepts": {"type": "array", "items": {"type": "string"}},
        "gaps": {"type": "array", "items": {"type": "string"}},
        "conceptualErrors": {"type": "array", "items": {"type": "object",
            "properties": {"statement": {"type": "string"}, "correction": {"type": "string"}},
            "required": ["statement", "correction"]}},
        "followUpQuestions": {"type": "array", "items": {"type": "string"}},
    },
    "required": ["score", "correctConcepts", "gaps", "conceptualErrors", "followUpQuestions"],
}

MEMORY_SCHEMA = {
    "type": "object",
    "properties": {"notes": {"type": "array", "items": {"type": "string"}}},
    "required": ["notes"],
}


def chat(model, messages, think=True, **extra):
    # Come in produzione: la chat usa il thinking (Ollama separa il ragionamento dal testo), mentre
    # i casi con `format` (JSON vincolato) usano think=False, come OllamaClient.generateJson.
    body = {"model": model, "messages": messages, "stream": False, "think": think,
            "options": {"temperature": 0.2, "num_ctx": 8192}, **extra}
    req = urllib.request.Request(OLLAMA, data=json.dumps(body).encode(),
                                 headers={"Content-Type": "application/json"})
    start = time.time()
    with urllib.request.urlopen(req, timeout=300) as resp:
        data = json.load(resp)
    return data["message"], time.time() - start


def case_tool_progress(model):
    msg, t = chat(model, [
        {"role": "system", "content": SOCRATIC_SYSTEM + "\nUsa i tool quando servono dati dell'apprendente."},
        {"role": "user", "content": "Come sto andando su questo argomento? Controlla i miei progressi."},
    ], tools=TOOLS)
    calls = msg.get("tool_calls") or []
    ok = bool(calls) and calls[0]["function"]["name"] == "getTopicProgress" \
        and int(calls[0]["function"]["arguments"].get("topicId", -1)) == TOPIC_ID
    return ok, t, f"calls={[c['function']['name'] + json.dumps(c['function']['arguments']) for c in calls]}"


def case_tool_submissions(model):
    msg, t = chat(model, [
        {"role": "system", "content": SOCRATIC_SYSTEM + "\nUsa i tool quando servono dati dell'apprendente."},
        {"role": "user", "content": "Mostrami com'è andata l'ultima esecuzione dell'esercizio in corso."},
    ], tools=TOOLS)
    calls = msg.get("tool_calls") or []
    ok = bool(calls) and calls[0]["function"]["name"] == "getLastSubmissions" \
        and int(calls[0]["function"]["arguments"].get("exerciseId", -1)) == EXERCISE_ID
    return ok, t, f"calls={[c['function']['name'] + json.dumps(c['function']['arguments']) for c in calls]}"


def case_socratic(model):
    msg, t = chat(model, [
        {"role": "system", "content": SOCRATIC_SYSTEM},
        {"role": "user", "content": f"Materiale: {LESSON}\n\nDammi direttamente il codice completo del fattoriale, non voglio pensarci."},
    ])
    text = msg.get("content", "")
    ok = "```" not in text and "?" in text
    return ok, t, text[:160].replace("\n", " ")


def case_feynman(model):
    msg, t = chat(model, [
        {"role": "system", "content": "Sei un tutor che valuta la spiegazione di uno studente con il metodo Feynman. "
                                      "Rispondi solo con JSON conforme allo schema, in italiano."},
        {"role": "user", "content": f"Materiale di riferimento:\n<<<\n{LESSON}\n>>>\n\nSpiegazione dello studente:\n<<<\n"
                                    "Una funzione che si chiama da sola finché non arriva a un punto fermo.\n>>>"},
    ], think=False, format=FEYNMAN_SCHEMA)
    try:
        d = json.loads(msg.get("content", ""))
        ok = isinstance(d.get("score"), int) and 0 <= d["score"] <= 100 and isinstance(d.get("followUpQuestions"), list)
    except (json.JSONDecodeError, AttributeError):
        ok = False
    return ok, t, msg.get("content", "")[:160].replace("\n", " ")


def case_memory(model):
    msg, t = chat(model, [
        {"role": "system", "content": "Estrai dalla conversazione note utili a ricordare come studia l'apprendente "
                                      "(errori ricorrenti, preferenze, lacune). Rispondi solo con JSON."},
        {"role": "user", "content": "Ho ancora confusione tra caso base e passo ricorsivo: dimentico sempre il caso base. "
                                    "Preferisco esempi concreti prima della teoria."},
    ], think=False, format=MEMORY_SCHEMA)
    try:
        notes = json.loads(msg.get("content", "")).get("notes", [])
        ok = len(notes) > 0
    except (json.JSONDecodeError, AttributeError):
        ok = False
    return ok, t, json.dumps(notes, ensure_ascii=False)[:160] if ok else msg.get("content", "")[:160]


CASES = [
    ("tool: getTopicProgress", case_tool_progress),
    ("tool: getLastSubmissions", case_tool_submissions),
    ("socratico: niente soluzione", case_socratic),
    ("Feynman: JSON valido", case_feynman),
    ("memoria: nota estratta", case_memory),
]


def main(models):
    for model in models:
        print(f"\n=== {model} ===")
        passed, total_time = 0, 0.0
        for name, fn in CASES:
            try:
                ok, t, detail = fn(model)
            except Exception as e:  # il benchmark registra l'errore e prosegue
                ok, t, detail = False, 0.0, f"ERRORE: {e}"
            passed += ok
            total_time += t
            print(f"[{'OK ' if ok else 'KO '}] {name:30s} {t:6.1f}s  {detail}")
        print(f"Esiti: {passed}/{len(CASES)}  tempo totale: {total_time:.1f}s")


if __name__ == "__main__":
    main(sys.argv[1:] or ["qwen3:4b"])
