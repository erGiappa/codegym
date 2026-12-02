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
