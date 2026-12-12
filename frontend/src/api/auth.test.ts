import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { fetchCurrentUser, login, logout, type CurrentUser } from './auth'
import { CSRF_HEADER } from './http'

/** Gerçek http.ts üzerinden: sözleşme (URL, yöntem, gövde) fetch seviyesinde doğrulanır. */
const fetchMock = vi.fn<typeof fetch>()

describe('auth API', () => {
  beforeEach(() => {
    fetchMock.mockReset()
    vi.stubGlobal('fetch', fetchMock)
    document.cookie = 'XSRF-TOKEN=abc; path=/'
  })

  afterEach(() => {
    vi.unstubAllGlobals()
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/'
  })

  it('S1-5: login → POST /api/auth/login, form gövdesi (username, password) ve CSRF başlığı', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))

    await expect(login('ali', 'gizli-1')).resolves.toBeUndefined()

    const [url, init] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/auth/login')
    expect(init?.method).toBe('POST')
    const form = init?.body as URLSearchParams
    expect(form.get('username')).toBe('ali')
    expect(form.get('password')).toBe('gizli-1')
    expect(new Headers(init?.headers).get(CSRF_HEADER)).toBe('abc')
  })

  it('S1-5 K3: yanlış bilgi → ApiError (sunucunun kodu ve Türkçe mesajı korunur)', async () => {
    fetchMock.mockResolvedValue(
      new Response(JSON.stringify({ code: 'ACCOUNT_INVALID_CREDENTIALS', detail: 'Kullanıcı adı veya şifre hatalı.' }),
        { status: 401 }),
    )

    await expect(login('ali', 'yanlis')).rejects.toMatchObject({
      status: 401,
      code: 'ACCOUNT_INVALID_CREDENTIALS',
      detail: 'Kullanıcı adı veya şifre hatalı.',
    })
  })

  it('S1-5 K5: logout → POST /api/auth/logout', async () => {
    fetchMock.mockResolvedValue(new Response(null, { status: 204 }))

    await logout()

    expect(fetchMock.mock.calls[0][0]).toBe('/api/auth/logout')
    expect(fetchMock.mock.calls[0][1]?.method).toBe('POST')
  })

  it('S1-5 K2: fetchCurrentUser → GET /api/auth/me ve kullanıcı bilgisi', async () => {
    const user: CurrentUser = {
      accountId: 1, employeeId: 5, username: 'ali', firstName: 'Ali', lastName: 'Yılmaz', role: 'ADMIN',
    }
    fetchMock.mockResolvedValue(new Response(JSON.stringify(user), { status: 200 }))

    await expect(fetchCurrentUser()).resolves.toEqual(user)
    expect(fetchMock.mock.calls[0][0]).toBe('/api/auth/me')
    expect(fetchMock.mock.calls[0][1]?.method).toBe('GET')
  })
})