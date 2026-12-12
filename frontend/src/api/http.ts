/**
 * Uygulamanın TEK HTTP istemcisi (Pure Fabrication / Protected Variations).
 * Bileşenler fetch'i doğrudan çağırmaz; burada toplanan sorumluluklar:
 * - CSRF (SPA kalıbı): değiştiren isteklerde XSRF-TOKEN cookie değeri X-XSRF-TOKEN başlığına konur.
 * - Hata biçimi: ProblemDetail (RFC 9457 + "code") → ApiError; ağ hatası da ApiError olur.
 * - Oturum düştü bildirimi: yalnızca 401 + AUTH_UNAUTHENTICATED (yanlış şifre 401'i oturum düşmesi DEĞİLDİR).
 * Güvenlik: istek/yanıt gövdesi hiçbir zaman loglanmaz (şifre içerebilir).
 */

export const CSRF_COOKIE = 'XSRF-TOKEN'
export const CSRF_HEADER = 'X-XSRF-TOKEN'

/** Kimlik istemeyen, sunucunun her yanıtta CSRF cookie'si yazdığı uç (S1-4 K8 ile kanıtlı). */
const CSRF_BOOTSTRAP_URL = '/actuator/health'
const UNSAFE_METHODS = new Set(['POST', 'PUT', 'PATCH', 'DELETE'])

export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'

export interface RequestOptions {
  method?: HttpMethod
  /** URLSearchParams → form gövdesi (giriş isteği); düz nesne → JSON. */
  body?: URLSearchParams | Record<string, unknown>
  signal?: AbortSignal
}

/** Sunucunun hata gövdesi; alanlar güvenilmez kabul edilir, tek tek tür kontrolünden geçer. */
interface ProblemBody {
  code?: unknown
  detail?: unknown
  errorId?: unknown
}

/** Bileşenlerin gördüğü tek hata türü. detail kullanıcıya gösterilebilir Türkçe metindir. */
export class ApiError extends Error {
  readonly status: number
  readonly code: string
  readonly detail: string
  readonly errorId: string | undefined

  constructor(status: number, code: string, detail: string, errorId?: string) {
    super(`${status} ${code}`)
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.detail = detail
    this.errorId = errorId
  }
}

type UnauthorizedListener = () => void
const unauthorizedListeners = new Set<UnauthorizedListener>()

/**
 * "Oturum yok/düştü" bildirimine abone olur (AuthProvider kullanır). Aboneliği kaldıran fonksiyon döner.
 * Bildirimi alan, duruma göre karar verir: açılıştaki anonim kullanıcı için 401 normaldir.
 */
export function onUnauthorized(listener: UnauthorizedListener): () => void {
  unauthorizedListeners.add(listener)
  return () => {
    unauthorizedListeners.delete(listener)
  }
}

/** Cookie değerini okur; yoksa veya boşsa (sunucu silmişse) undefined. */
export function readCookie(name: string): string | undefined {
  const prefix = `${name}=`
  for (const part of document.cookie.split(';')) {
    const trimmed = part.trim()
    if (trimmed.startsWith(prefix)) {
      const value = trimmed.slice(prefix.length)
      return value === '' ? undefined : decodeURIComponent(value)
    }
  }
  return undefined
}

/** fetch'in ağ hatasını ApiError'a çevirir; iptal (AbortError) olduğu gibi yükselir. */
async function safeFetch(url: string, init: RequestInit): Promise<Response> {
  try {
    return await fetch(url, init)
  } catch (error) {
    if (error instanceof DOMException && error.name === 'AbortError') {
      throw error
    }
    throw new ApiError(0, 'NETWORK_ERROR', 'Sunucuya ulaşılamadı. Bağlantınızı kontrol edin.')
  }
}

/**
 * CSRF token'ını garanti eder. Çıkış yanıtı token cookie'sini siler; hemen ardından yapılan giriş
 * token'sız kalmasın diye önce kimlik istemeyen bir GET ile sunucudan yenisi alınır (S1-5 tasarım bulgusu).
 */
async function ensureCsrfToken(signal?: AbortSignal): Promise<string> {
  const existing = readCookie(CSRF_COOKIE)
  if (existing) {
    return existing
  }
  await safeFetch(CSRF_BOOTSTRAP_URL, { method: 'GET', credentials: 'same-origin', signal })
  const fresh = readCookie(CSRF_COOKIE)
  if (!fresh) {
    throw new ApiError(0, 'CSRF_UNAVAILABLE', 'Güvenlik anahtarı alınamadı. Sayfayı yenileyip tekrar deneyin.')
  }
  return fresh
}

/** Sunucu gövde vermediğinde (ör. 502 HTML) gösterilecek genel mesaj. */
function genericDetail(status: number): string {
  return status >= 500 ? 'Sunucuda beklenmeyen bir hata oluştu.' : 'İstek tamamlanamadı.'
}

/** Hata yanıtını ApiError'a çevirir; gövde JSON değilse HTTP_<durum> kodu kullanılır. */
async function toApiError(response: Response): Promise<ApiError> {
  let problem: ProblemBody = {}
  try {
    problem = (await response.json()) as ProblemBody
  } catch {
    // gövde JSON değil (ör. ters vekil sunucunun HTML hata sayfası): genel mesaj kullanılır
  }
  const code = typeof problem.code === 'string' ? problem.code : `HTTP_${response.status}`
  const detail = typeof problem.detail === 'string' ? problem.detail : genericDetail(response.status)
  const errorId = typeof problem.errorId === 'string' ? problem.errorId : undefined
  return new ApiError(response.status, code, detail, errorId)
}

/**
 * API isteği. 204 → undefined; 2xx → JSON gövde; aksi hâlde ApiError fırlatır.
 * @param path yalnızca uygulama içi yol (ör. "/api/auth/me"); aynı köken, cookie'ler otomatik gider
 */
export async function request<T = void>(path: string, options: RequestOptions = {}): Promise<T> {
  const method = options.method ?? 'GET'
  const headers = new Headers({ Accept: 'application/json, application/problem+json' })

  let body: BodyInit | undefined
  if (options.body instanceof URLSearchParams) {
    body = options.body // tarayıcı Content-Type'ı form olarak kendisi koyar
  } else if (options.body !== undefined) {
    headers.set('Content-Type', 'application/json')
    body = JSON.stringify(options.body)
  }

  if (UNSAFE_METHODS.has(method)) {
    headers.set(CSRF_HEADER, await ensureCsrfToken(options.signal))
  }

  const response = await safeFetch(path, {
    method,
    headers,
    body,
    credentials: 'same-origin',
    signal: options.signal,
  })

  if (import.meta.env.DEV) {
    console.debug(`[http] ${method} ${path} → ${response.status}`) // yalnızca geliştirmede; gövde yazılmaz
  }

  if (!response.ok) {
    const error = await toApiError(response)
    if (error.status === 401 && error.code === 'AUTH_UNAUTHENTICATED') {
      unauthorizedListeners.forEach((listener) => listener())
    }
    throw error
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}