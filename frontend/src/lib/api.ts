import type { Session } from './types'

const KEY = 'devtec.session'

export function getSession(): Session | null {
  try {
    const raw = localStorage.getItem(KEY)
    if (!raw) return null
    const s = JSON.parse(raw) as Session
    if (new Date(s.expiresAt).getTime() < Date.now()) { localStorage.removeItem(KEY); return null }
    return s
  } catch { return null }
}
export function setSession(s: Session | null) {
  if (s) localStorage.setItem(KEY, JSON.stringify(s)); else localStorage.removeItem(KEY)
}

export class ApiError extends Error {
  status: number
  errors: Record<string, string>
  constructor(status: number, message: string, errors: Record<string, string> = {}) {
    super(message); this.status = status; this.errors = errors
  }
}

async function request<T>(method: string, path: string, body?: unknown): Promise<T> {
  const s = getSession()
  let res: Response
  try {
    const isForm = body instanceof FormData
    res = await fetch('/api' + path, {
      method,
      headers: { ...(isForm ? {} : { 'Content-Type': 'application/json' }), ...(s ? { Authorization: `Bearer ${s.token}` } : {}) },
      body: body === undefined ? undefined : isForm ? body : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'Serveur injoignable. Vérifiez que le back Spring Boot est démarré (port 8080).')
  }
  if (res.status === 204) return undefined as T
  let data: any = null
  try { data = await res.json() } catch { /* corps vide */ }
  if (!res.ok) {
    if (res.status === 401 && s && path !== '/auth/login') {
      setSession(null)
      window.dispatchEvent(new Event('devtec:logout'))
    }
    const fallback = res.status === 401 ? 'Session expirée, reconnectez-vous.' : res.status === 403 ? 'Accès refusé pour votre rôle.' : res.status >= 500 ? `Erreur du serveur (HTTP ${res.status}) : consultez la console du back Spring Boot.` : `Une erreur est survenue (HTTP ${res.status}).`
    throw new ApiError(res.status, data?.message ?? fallback, data?.errors ?? {})
  }
  return data as T
}

export const api = {
  get: <T>(p: string) => request<T>('GET', p),
  post: <T>(p: string, b?: unknown) => request<T>('POST', p, b ?? {}),
  put: <T>(p: string, b: unknown) => request<T>('PUT', p, b),
  patch: <T>(p: string, b?: unknown) => request<T>('PATCH', p, b ?? {}),
  del: <T = void>(p: string) => request<T>('DELETE', p),
  /** Envoi multipart (fichier joint). */
  form: <T>(p: string, b: FormData) => request<T>('POST', p, b),
}

/** Télécharge un fichier protégé (jeton JWT) et le propose à l'enregistrement. */
export async function telecharger(path: string, nom: string) {
  const s = getSession()
  const res = await fetch('/api' + path, { headers: s ? { Authorization: `Bearer ${s.token}` } : {} })
  if (!res.ok) {
    let msg = `Téléchargement impossible (HTTP ${res.status}).`
    try { msg = (await res.json())?.message ?? msg } catch { /* corps vide */ }
    throw new Error(msg)
  }
  const url = URL.createObjectURL(await res.blob())
  const a = document.createElement('a')
  a.href = url; a.download = nom
  document.body.appendChild(a); a.click(); a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 5000)
}

export function qs(params: Record<string, string | number | null | undefined>) {
  const e = Object.entries(params).filter(([, v]) => v !== null && v !== undefined && v !== '')
  return e.length ? '?' + e.map(([k, v]) => `${k}=${encodeURIComponent(String(v))}`).join('&') : ''
}
