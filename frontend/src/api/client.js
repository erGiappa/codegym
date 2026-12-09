// Client HTTP unico verso il backend.
// Gestisce sessione (cookie), token CSRF e conversione degli errori.

export class ApiError extends Error {
  constructor(status, message, fieldErrors = {}) {
    super(message);
    this.status = status;
    this.fieldErrors = fieldErrors;
  }
}

function readCookie(name) {
  const match = document.cookie.split('; ').find((c) => c.startsWith(`${name}=`));
  return match ? decodeURIComponent(match.split('=')[1]) : null;
}

const UNSAFE_METHODS = ['POST', 'PUT', 'PATCH', 'DELETE'];

async function ensureCsrfCookie() {
  if (!readCookie('XSRF-TOKEN')) {
    await fetch('/api/auth/csrf', { credentials: 'same-origin' });
  }
}

export async function apiRequest(path, { method = 'GET', body, form } = {}) {
  const headers = {};
  let payload;

  if (UNSAFE_METHODS.includes(method)) {
    await ensureCsrfCookie();
    headers['X-XSRF-TOKEN'] = readCookie('XSRF-TOKEN');
  }
  if (form) {
    payload = new URLSearchParams(form);
  } else if (body !== undefined) {
    headers['Content-Type'] = 'application/json';
    payload = JSON.stringify(body);
  }

  const response = await fetch(`/api${path}`, {
    method,
    headers,
    body: payload,
    credentials: 'same-origin',
  });

  if (!response.ok) {
    // Il backend risponde con ProblemDetail: `detail` (messaggio) ed eventuali `errors` per campo.
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(
      response.status,
      problem.detail || `Richiesta fallita (${response.status})`,
      problem.errors,
    );
  }
  if (response.status === 204) {
    return null;
  }
  return response.json();
}

/**
 * Richiesta POST con risposta in streaming (NDJSON: una riga JSON per evento). `onEvent` riceve ogni
 * evento già decodificato; se lancia un'eccezione, lo stream viene interrotto e l'errore risale al chiamante.
 */
export async function apiStream(path, body, onEvent) {
  await ensureCsrfCookie();
  const response = await fetch(`/api${path}`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': readCookie('XSRF-TOKEN') },
    body: JSON.stringify(body),
    credentials: 'same-origin',
  });
  if (!response.ok) {
    const problem = await response.json().catch(() => ({}));
    throw new ApiError(response.status, problem.detail || `Richiesta fallita (${response.status})`, problem.errors);
  }

  const reader = response.body.getReader();
  const decoder = new TextDecoder();
  let buffer = '';
  for (;;) {
    const { done, value } = await reader.read();
    if (done) break;
    buffer += decoder.decode(value, { stream: true });
    let newline = buffer.indexOf('\n');
    while (newline >= 0) {
      const line = buffer.slice(0, newline).trim();
      buffer = buffer.slice(newline + 1);
      if (line) onEvent(JSON.parse(line));
      newline = buffer.indexOf('\n');
    }
  }
  const rest = buffer.trim();
  if (rest) onEvent(JSON.parse(rest));
}
