import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { ApiError, CSRF_HEADER, onUnauthorized, request } from './http'

/** Sunucu gibi davranan sahte fetch; çağrılar incelenebilir. */
const fetchMock = vi.fn<typeof fetch>()

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

function setCsrfCookie(value: string): void {
  document.cookie = `XSRF-TOKEN=${value}; path=/`
}

function clearCsrfCookie(): void {
  document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/'
}

/** n. çağrının istek başlıkları. */
function headersOf(callIndex: number): Headers {
  return new Headers(fetchMock.mock.calls[callIndex][1]?.headers)
}

describe('http.request', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
    clearCsrfCookie()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    clearCsrfCookie()
  })

  it('S1-5 K7: GET isteğine CSRF başlığı eklenmez; cookie aynı kökenle gider; JSON döner', async () => {
    setCsrfCookie('abc')
    fetchMock.mockResolvedValue(json(200, { ok: true }))

    const result = await request<{ ok: boolean }>('/api/x')

    expect(result).toEqual({ ok: true })
    expect(headersOf(0).has(CSRF_HEADER)).toBe(false)
    expect(fetchMock.mock.calls[0][1]?.credentials).toBe('same-origin')
  })

  it('S1-5 K7: değiştiren istekte X-XSRF-TOKEN = cookie değeri', async () => {
    setCsrfCookie('abc')
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))

    await request('/api/x', { method: 'POST', body: { a: 1 } })

    expect(headersOf(0).get(CSRF_HEADER)).toBe('abc')
    expect(headersOf(0).get('Content-Type')).toBe('application/json')
  })

  it('S1-5 K5: cookie yoksa (çıkış sonrası) önce yeni token alınır, sonra istek gönderilir', async () => {
    fetchMock.mockImplementation((input) => {
      if (input === '/actuator/health') {
        setCsrfCookie('fresh') // sunucu yeni token cookie'si yazar
        return Promise.resolve(json(200, { status: 'UP' }))
      }
      return Promise.resolve(new Response(null, { status: 204 }))
    })

    await request('/api/auth/login', { method: 'POST', body: new URLSearchParams({ username: 'u' }) })

    expect(fetchMock.mock.calls.map((call) => call[0])).toEqual(['/actuator/health', '/api/auth/login'])
    expect(headersOf(1).get(CSRF_HEADER)).toBe('fresh')
  })

  it('S1-5 K5: yeni token da alınamazsa istek GÖNDERİLMEZ, CSRF_UNAVAILABLE fırlatılır', async () => {
    fetchMock.mockResolvedValue(json(200, { status: 'UP' })) // cookie yazmayan sunucu

    await expect(request('/api/x', { method: 'POST' })).rejects.toMatchObject({ code: 'CSRF_UNAVAILABLE' })
    expect(fetchMock).toHaveBeenCalledTimes(1) // yalnızca token denemesi
  })

  it('form gövdesi (URLSearchParams) olduğu gibi gider; JSON Content-Type eklenmez', async () => {
    setCsrfCookie('abc')
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))
    const form = new URLSearchParams({ username: 'u', password: 'p' })

    await request('/api/auth/login', { method: 'POST', body: form })

    expect(fetchMock.mock.calls[0][1]?.body).toBe(form)
    expect(headersOf(0).has('Content-Type')).toBe(false)
  })

  it('204 → undefined', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))

    await expect(request('/api/x')).resolves.toBeUndefined()
  })

  it('ProblemDetail hata gövdesi → ApiError (durum, kod, Türkçe mesaj, errorId)', async () => {
    fetchMock.mockResolvedValue(json(500, { status: 500, code: 'INTERNAL_ERROR', detail: 'Hata.', errorId: 'e-1' }))

    const error = await request('/api/x').catch((e: unknown) => e)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 500, code: 'INTERNAL_ERROR', detail: 'Hata.', errorId: 'e-1' })
  })

  it('JSON olmayan hata gövdesi (ör. 502 HTML) → HTTP_502 ve genel mesaj', async () => {
    fetchMock.mockResolvedValue(new Response('<html>Bad Gateway</html>', { status: 502 }))

    await expect(request('/api/x')).rejects.toMatchObject({
      status: 502,
      code: 'HTTP_502',
      detail: 'Sunucuda beklenmeyen bir hata oluştu.',
    })
  })

  it('ağ hatası → ApiError NETWORK_ERROR', async () => {
    fetchMock.mockRejectedValue(new TypeError('Failed to fetch'))

    await expect(request('/api/x')).rejects.toMatchObject({ status: 0, code: 'NETWORK_ERROR' })
  })

  it('S1-5 K6: yalnızca AUTH_UNAUTHENTICATED "oturum düştü" bildirir; yanlış şifre 401 bildirmez; abonelik kaldırılabilir', async () => {
    const listener = vi.fn()
    const unsubscribe = onUnauthorized(listener)

    fetchMock.mockResolvedValueOnce(json(401, { code: 'ACCOUNT_INVALID_CREDENTIALS', detail: 'x' }))
    await request('/api/auth/me').catch(() => undefined)
    expect(listener).not.toHaveBeenCalled()

    fetchMock.mockResolvedValueOnce(json(401, { code: 'AUTH_UNAUTHENTICATED', detail: 'x' }))
    await request('/api/auth/me').catch(() => undefined)
    expect(listener).toHaveBeenCalledTimes(1)

    unsubscribe()
    fetchMock.mockResolvedValueOnce(json(401, { code: 'AUTH_UNAUTHENTICATED', detail: 'x' }))
    await request('/api/auth/me').catch(() => undefined)
    expect(listener).toHaveBeenCalledTimes(1) // abonelik kalktı
  })
})