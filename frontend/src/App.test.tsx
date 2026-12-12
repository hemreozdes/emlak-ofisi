import { act, render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { afterEach, describe, expect, it, vi } from 'vitest'
import App from './App'
import { readCookie, request } from './api/http'
import { AuthProvider } from './features/auth/AuthProvider'

/**
 * Uçtan uca (tarayıcısız): GERÇEK http.ts, auth.ts, AuthProvider, RequireAuth, LoginPage, AppLayout.
 * Yalnızca ağ katmanı sahte: fakeServer, gerçek sunucu gibi CSRF çiftini doğrular ve çıkışta token'ı siler.
 */
const USER = { accountId: 1, employeeId: 5, username: 'ali', firstName: 'Ali', lastName: 'Yılmaz', role: 'ADMIN' }

function json(status: number, body: unknown): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

function problem(status: number, code: string, detail = 'x'): Response {
  return json(status, { status, code, detail })
}

function clearCsrfCookie(): void {
  document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT; path=/'
}

/** Sunucu davranışının küçük bir modeli (S1-4'te gerçek sunucuda kanıtlanan kurallar). */
function fakeServer(options: { loggedIn: boolean; logoutFails?: boolean }) {
  let loggedIn = options.loggedIn
  let tokenCounter = 0
  const issueToken = () => {
    document.cookie = `XSRF-TOKEN=t${++tokenCounter}; path=/`
  }

  return vi.fn<typeof fetch>(async (input, init) => {
    const url = String(input)
    const method = init?.method ?? 'GET'

    if (method !== 'GET') {
      const header = new Headers(init?.headers).get('X-XSRF-TOKEN')
      if (!header || header !== readCookie('XSRF-TOKEN')) {
        return problem(403, 'AUTH_CSRF_INVALID') // double-submit kuralı
      }
    }
    if (url === '/actuator/health') {
      if (!readCookie('XSRF-TOKEN')) {
        issueToken()
      }
      return json(200, { status: 'UP' })
    }
    if (url === '/api/auth/me') {
      return loggedIn ? json(200, USER) : problem(401, 'AUTH_UNAUTHENTICATED')
    }
    if (url === '/api/auth/login') {
      const form = init?.body as URLSearchParams
      if (form.get('password') === 'dogru-sifre') {
        loggedIn = true
        issueToken() // sunucu girişte token'ı yeniler
        return new Response(null, { status: 204 })
      }
      return problem(401, 'ACCOUNT_INVALID_CREDENTIALS', 'Kullanıcı adı veya şifre hatalı.')
    }
    if (url === '/api/auth/logout') {
      if (options.logoutFails) {
        throw new TypeError('Failed to fetch')
      }
      loggedIn = false
      clearCsrfCookie() // sunucu çıkışta token'ı siler (S1-4 K11'de gözlendi)
      return new Response(null, { status: 204 })
    }
    if (url === '/api/oturum-dustu') {
      loggedIn = false
      return problem(401, 'AUTH_UNAUTHENTICATED') // 2 saat işlemsizlik sonrası herhangi bir API
    }
    return problem(404, 'HTTP_404')
  })
}

function renderApp(server: ReturnType<typeof fakeServer>) {
  vi.stubGlobal('fetch', server)
  render(
    <MemoryRouter initialEntries={['/']}>
      <AuthProvider>
        <App />
      </AuthProvider>
    </MemoryRouter>,
  )
}

async function loginWith(password: string) {
  await userEvent.type(await screen.findByLabelText('Kullanıcı adı'), 'ali')
  await userEvent.type(screen.getByLabelText('Şifre'), password)
  await userEvent.click(screen.getByRole('button', { name: 'Giriş yap' }))
}

describe('App (uçtan uca)', () => {
  afterEach(() => {
    vi.unstubAllGlobals()
    clearCsrfCookie()
  })

  it('S0-7 + S1-5 K2: giriş yapmış kullanıcı düzeni, kendi adını, rolünü ve sağlık kartını görür', async () => {
    renderApp(fakeServer({ loggedIn: true }))

    expect(await screen.findByRole('heading', { name: 'Emlak Ofisi' })).toBeInTheDocument()
    expect(screen.getByText('Ali Yılmaz')).toBeInTheDocument()
    expect(screen.getByText('Yönetici')).toBeInTheDocument()
    expect(await screen.findByText('Sistem çalışıyor')).toBeInTheDocument()
  })

  it('S1-5 K1: girişsiz kullanıcı ana sayfa yerine giriş ekranını görür', async () => {
    renderApp(fakeServer({ loggedIn: false }))

    expect(await screen.findByRole('heading', { name: 'Emlak Ofisi · Giriş' })).toBeInTheDocument()
  })

  it('S1-5 K3+K2+K5: yanlış şifre → mesaj; doğru şifre → düzen; çıkış → giriş; SAYFA YENİLENMEDEN tekrar giriş', async () => {
    renderApp(fakeServer({ loggedIn: false }))

    await loginWith('yanlis')
    expect(await screen.findByRole('alert')).toHaveTextContent('Kullanıcı adı veya şifre hatalı.')

    await loginWith('dogru-sifre')
    expect(await screen.findByText('Ali Yılmaz')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Çıkış yap' }))
    expect(await screen.findByRole('heading', { name: 'Emlak Ofisi · Giriş' })).toBeInTheDocument()
    expect(screen.queryByRole('alert')).not.toBeInTheDocument() // kendi isteğiyle çıktı: uyarı yok
    expect(readCookie('XSRF-TOKEN')).toBeUndefined()            // sunucu token'ı sildi

    await loginWith('dogru-sifre') // ensureCsrfToken yeni token almazsa burada 403 olurdu
    expect(await screen.findByText('Ali Yılmaz')).toBeInTheDocument()
  })

  it('S1-5 K6: oturum düşünce "sona erdi" mesajıyla girişe; tekrar girişte düzene dönülür', async () => {
    renderApp(fakeServer({ loggedIn: true }))
    expect(await screen.findByText('Ali Yılmaz')).toBeInTheDocument()

    await act(async () => {
      await request('/api/oturum-dustu').catch(() => undefined) // herhangi bir API çağrısı 401 alır
    })

    expect(await screen.findByRole('alert')).toHaveTextContent('Oturumunuz sona erdi. Lütfen tekrar giriş yapın.')
    await loginWith('dogru-sifre')
    expect(await screen.findByText('Ali Yılmaz')).toBeInTheDocument()
  })

  it('S1-5 K5: çıkış başarısızsa kullanıcı uyarılır ve oturumda kalır', async () => {
    renderApp(fakeServer({ loggedIn: true, logoutFails: true }))
    expect(await screen.findByText('Ali Yılmaz')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Çıkış yap' }))

    expect(await screen.findByRole('alert')).toHaveTextContent('Çıkış yapılamadı. Lütfen tekrar deneyin.')
    expect(screen.getByText('Ali Yılmaz')).toBeInTheDocument()
  })
})