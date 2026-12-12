import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { useState } from 'react'
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { fetchCurrentUser, login, logout, type CurrentUser } from '../../api/auth'
import { ApiError, request } from '../../api/http'
import { useAuth } from './AuthContext'
import { AuthProvider } from './AuthProvider'

// API katmanı sahte: burada yalnızca durum geçişleri sınanır (sözleşme auth.test.ts'te).
// http.ts GERÇEK: "oturum düştü" bildirimi gerçek bağlantı üzerinden tetiklenir.
vi.mock('../../api/auth', () => ({ login: vi.fn(), logout: vi.fn(), fetchCurrentUser: vi.fn() }))

const USER: CurrentUser = {
  accountId: 1, employeeId: 5, username: 'ali', firstName: 'Ali', lastName: 'Yılmaz', role: 'ADMIN',
}

/** Durumu ekrana yazan ve işlemleri tetikleyen test bileşeni. */
function Probe() {
  const { state, signIn, signOut } = useAuth()
  const [lastError, setLastError] = useState('')
  const capture = (error: unknown) => setLastError(error instanceof ApiError ? error.code : 'unknown')
  return (
    <div>
      <span data-testid="status">{state.status}</span>
      <span data-testid="reason">{state.status === 'anonymous' ? (state.reason ?? '') : ''}</span>
      <span data-testid="user">{state.status === 'authenticated' ? state.user.firstName : ''}</span>
      <span data-testid="error">{lastError}</span>
      <button onClick={() => void signIn('ali', 'p').catch(capture)}>giris</button>
      <button onClick={() => void signOut().catch(capture)}>cikis</button>
    </div>
  )
}

const text = (testId: string) => screen.getByTestId(testId).textContent

function renderWithProvider() {
  render(
    <AuthProvider>
      <Probe />
    </AuthProvider>,
  )
}

async function waitForStatus(status: string) {
  await waitFor(() => expect(text('status')).toBe(status))
}

describe('AuthProvider', () => {
  beforeEach(() => {
    vi.resetAllMocks()
  })

  afterEach(() => {
    vi.unstubAllGlobals()
  })

  it('S1-5 K2: açılışta oturum varsa loading → authenticated', async () => {
    vi.mocked(fetchCurrentUser).mockResolvedValue(USER)
    renderWithProvider()

    expect(text('status')).toBe('loading')
    await waitForStatus('authenticated')
    expect(text('user')).toBe('Ali')
  })

  it('S1-5 K1: açılışta 401 → anonymous, neden yok (normal durum, "oturum sona erdi" denmez)', async () => {
    vi.mocked(fetchCurrentUser).mockRejectedValue(new ApiError(401, 'AUTH_UNAUTHENTICATED', 'x'))
    renderWithProvider()

    await waitForStatus('anonymous')
    expect(text('reason')).toBe('')
  })

  it('S1-5 K4: açılışta hesap pasif (403 ACCOUNT_DISABLED) → anonymous(disabled)', async () => {
    vi.mocked(fetchCurrentUser).mockRejectedValue(new ApiError(403, 'ACCOUNT_DISABLED', 'x'))
    renderWithProvider()

    await waitForStatus('anonymous')
    expect(text('reason')).toBe('disabled')
  })

  it('açılışta sunucuya ulaşılamazsa → anonymous(unavailable)', async () => {
    vi.mocked(fetchCurrentUser).mockRejectedValue(new ApiError(0, 'NETWORK_ERROR', 'x'))
    renderWithProvider()

    await waitForStatus('anonymous')
    expect(text('reason')).toBe('unavailable')
  })

  it('S1-5 K2: signIn → login + /me → authenticated', async () => {
    vi.mocked(fetchCurrentUser)
      .mockRejectedValueOnce(new ApiError(401, 'AUTH_UNAUTHENTICATED', 'x')) // açılış
      .mockResolvedValueOnce(USER)                                           // giriş sonrası
    vi.mocked(login).mockResolvedValue(undefined)
    renderWithProvider()
    await waitForStatus('anonymous')

    await userEvent.click(screen.getByRole('button', { name: 'giris' }))

    await waitForStatus('authenticated')
    expect(login).toHaveBeenCalledWith('ali', 'p')
    expect(text('user')).toBe('Ali')
  })

  it('S1-5 K3: signIn başarısız → anonymous kalır, hata çağırana iletilir', async () => {
    vi.mocked(fetchCurrentUser).mockRejectedValue(new ApiError(401, 'AUTH_UNAUTHENTICATED', 'x'))
    vi.mocked(login).mockRejectedValue(new ApiError(401, 'ACCOUNT_INVALID_CREDENTIALS', 'x'))
    renderWithProvider()
    await waitForStatus('anonymous')

    await userEvent.click(screen.getByRole('button', { name: 'giris' }))

    await waitFor(() => expect(text('error')).toBe('ACCOUNT_INVALID_CREDENTIALS'))
    expect(text('status')).toBe('anonymous')
  })

  it('S1-5 K6: giriş yapmışken herhangi bir API AUTH_UNAUTHENTICATED dönerse → anonymous(expired)', async () => {
    vi.mocked(fetchCurrentUser).mockResolvedValue(USER)
    renderWithProvider()
    await waitForStatus('authenticated')

    vi.stubGlobal('fetch', vi.fn<typeof fetch>().mockResolvedValue(
      new Response(JSON.stringify({ code: 'AUTH_UNAUTHENTICATED', detail: 'x' }), { status: 401 })))
    await act(async () => {
      await request('/api/herhangi').catch(() => undefined) // gerçek http.ts bildirimi
    })

    await waitForStatus('anonymous')
    expect(text('reason')).toBe('expired')
  })

  it('S1-5 K6: anonimken gelen 401 bildirimi "expired" yapmaz', async () => {
    vi.mocked(fetchCurrentUser).mockRejectedValue(new ApiError(401, 'AUTH_UNAUTHENTICATED', 'x'))
    renderWithProvider()
    await waitForStatus('anonymous')

    vi.stubGlobal('fetch', vi.fn<typeof fetch>().mockResolvedValue(
      new Response(JSON.stringify({ code: 'AUTH_UNAUTHENTICATED', detail: 'x' }), { status: 401 })))
    await act(async () => {
      await request('/api/herhangi').catch(() => undefined)
    })

    expect(text('status')).toBe('anonymous')
    expect(text('reason')).toBe('')
  })

  it('S1-5 K5: signOut başarılı → anonymous(signedOut)', async () => {
    vi.mocked(fetchCurrentUser).mockResolvedValue(USER)
    vi.mocked(logout).mockResolvedValue(undefined)
    renderWithProvider()
    await waitForStatus('authenticated')

    await userEvent.click(screen.getByRole('button', { name: 'cikis' }))

    await waitForStatus('anonymous')
    expect(text('reason')).toBe('signedOut')
  })

  it('S1-5 K5: signOut başarısız → authenticated KALIR, hata iletilir (kullanıcı "çıktım" sanmaz)', async () => {
    vi.mocked(fetchCurrentUser).mockResolvedValue(USER)
    vi.mocked(logout).mockRejectedValue(new ApiError(0, 'NETWORK_ERROR', 'x'))
    renderWithProvider()
    await waitForStatus('authenticated')

    await userEvent.click(screen.getByRole('button', { name: 'cikis' }))

    await waitFor(() => expect(text('error')).toBe('NETWORK_ERROR'))
    expect(text('status')).toBe('authenticated')
  })

  it('useAuth, AuthProvider dışında açık hata verir', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {}) // React'in beklenen hata logunu sustur

    expect(() => render(<Probe />)).toThrow('useAuth, AuthProvider içinde kullanılmalı.')
  })
})