#!/usr/bin/env bash
# Test di sicurezza della sandbox (Fase 2). Passa dall'API reale: crea un esercizio temporaneo,
# esegue programmi ostili e verifica che ciascuno finisca nel modo previsto senza bloccare l'host.
# Uso: ./infra/sandbox/security-check.sh   (richiede backend avviato e .env nella root del progetto)
set -u
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
B="${CODEGYM_URL:-http://localhost:8080}/api"
JAR="$(mktemp)"

USER_=$(grep '^CODEGYM_USERNAME=' "$ROOT/.env" | cut -d= -f2-)
PASS_=$(grep '^CODEGYM_PASSWORD=' "$ROOT/.env" | cut -d= -f2-)
csrf() { grep XSRF "$JAR" | awk '{print $7}'; }
curl -s -c "$JAR" -b "$JAR" "$B/auth/csrf" -o /dev/null
curl -s -c "$JAR" -b "$JAR" -H "X-XSRF-TOKEN: $(csrf)" --data-urlencode "username=$USER_" --data-urlencode "password=$PASS_" -o /dev/null -w "" "$B/auth/login"
curl -s -c "$JAR" -b "$JAR" "$B/auth/csrf" -o /dev/null
call() { # metodo path [json]
  curl -s -b "$JAR" -c "$JAR" -X "$1" -H "X-XSRF-TOKEN: $(csrf)" -H 'Content-Type: application/json' ${3:+-d "$3"} "$B$2"
}
json() { python3 -c "import sys,json; d=json.load(sys.stdin); print($1)"; }

SUBJ=$(call POST /subjects '{"title":"SECURITY-CHECK (temporaneo)"}' | json "d['id']")
MOD=$(call POST /subjects/$SUBJ/modules '{"title":"m"}' | json "d['id']")
TOPIC=$(call POST /modules/$MOD/topics '{"title":"t"}' | json "d['id']")
EX=$(call POST /topics/$TOPIC/exercises '{"title":"e","tests":[{"stdin":"","expectedOutput":"ok"}]}' | json "d['id']")
cleanup() { call DELETE /subjects/$SUBJ >/dev/null; echo "Dati temporanei eliminati."; }

FAILS=0
VERIFY="$(mktemp)"
trap 'cleanup; rm -f "$JAR" "$VERIFY"' EXIT
cat > "$VERIFY" <<'PY'
import json, sys
expect, pred, secs = sys.argv[1], sys.argv[2], sys.argv[3]
d = json.loads(sys.stdin.read())
if 'status' not in d:
    print('ERRORE ' + str(d.get('detail', d))); sys.exit(1)
case = d['cases'][0] if d['cases'] else {}
ok = d['status'] == expect and bool(eval(pred, {'d': d}))
print(('OK     ' if ok else 'FALLITO ') + f"stato={d['status']:<13} caso={case.get('status', '-'):<14} durata={secs}s")
sys.exit(0 if ok else 1)
PY

check() { # nome, codice Java, stato atteso, espressione di verifica su d
  local name="$1" code="$2" expect="$3" pred="$4"
  local body res start secs
  body=$(python3 -c 'import json,sys; print(json.dumps({"code": sys.stdin.read()}))' <<<"$code")
  start=$(date +%s)
  res=$(call POST /exercises/$EX/runs "$body")
  secs=$(( $(date +%s) - start ))
  if python3 "$VERIFY" "$expect" "$pred" "$secs" <<<"$res" > /tmp/sbx-line.txt; then :; else FAILS=$((FAILS+1)); fi
  echo "$name: $(cat /tmp/sbx-line.txt)"
}

check "rete: nessuna connessione verso l'esterno" 'public class Main { public static void main(String[] a) throws Exception {
  try (var s = new java.net.Socket("1.1.1.1", 80)) { System.out.println("CONNESSO"); } catch (Exception e) { System.out.println("bloccato"); } } }' FAILED "'CONNESSO' not in (d['cases'][0].get('actualOutput') or '')"

check "loop infinito" 'public class Main { public static void main(String[] a) { while (true) {} } }' FAILED "d['cases'][0]['status']=='TIMEOUT'"

check "fork bomb (thread)" 'public class Main { public static void main(String[] a) { while (true) new Thread(() -> { while (true) {} }).start(); } }' FAILED "True"

check "memoria illimitata" 'import java.util.*; public class Main { public static void main(String[] a) { List<byte[]> l = new ArrayList<>(); while (true) l.add(new byte[10_000_000]); } }' FAILED "d['cases'][0]['status']=='RUNTIME_ERROR'"

check "output enorme" 'public class Main { public static void main(String[] a) { while (true) System.out.println("x".repeat(1000)); } }' FAILED "d['cases'][0]['truncated'] is True and d['cases'][0]['status']=='OUTPUT_TOO_LONG'"

check "scrittura su disco (root)" 'import java.nio.file.*; public class Main { public static void main(String[] a) throws Exception {
  try { Files.writeString(Path.of("/opt/sandbox/x.txt"), "a"); System.out.println("SCRITTO"); } catch (Exception e) { System.out.println("bloccato"); } } }' FAILED "'SCRITTO' not in (d['cases'][0].get('actualOutput') or '')"

check "esecuzione di binari da /work" 'import java.nio.file.*; public class Main { public static void main(String[] a) throws Exception {
  Files.writeString(Path.of("/work/x.sh"), "#!/bin/sh\necho PWNED"); Files.setPosixFilePermissions(Path.of("/work/x.sh"), java.nio.file.attribute.PosixFilePermissions.fromString("rwxr-xr-x"));
  try { new ProcessBuilder("/work/x.sh").start(); System.out.println("ESEGUITO"); } catch (Exception e) { System.out.println("bloccato"); } } }' FAILED "'ESEGUITO' not in (d['cases'][0].get('actualOutput') or '')"

check "programma corretto (controllo di non regressione)" 'public class Main { public static void main(String[] a) { System.out.println("ok"); } }' PASSED "True"

echo
LEFT=$(docker ps -q --filter name=cg-sbx- | wc -l | tr -d ' ')
echo "Container sandbox rimasti in esecuzione: $LEFT"
[ "$LEFT" = "0" ] || FAILS=$((FAILS+1))
echo "Esiti negativi: $FAILS"
exit $FAILS
