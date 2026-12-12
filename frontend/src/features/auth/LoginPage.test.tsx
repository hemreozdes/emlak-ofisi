import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, Route, Routes, type InitialEntry } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import type { CurrentUser } from '../../api/auth'
import { ApiError } from '../../api/http'
import { AuthContext, type AuthContextValue, type AuthState } from './AuthContext'
import { LoginPage } from './LoginPage'

const USER: CurrentUser = {
  accountId: 1, employeeId: 5, username: 'ali', firstName: 'Ali', lastName: 'Yılmaz', role: 'ADMIN',
}

/** LoginPage yalnızca useAuth'a bağlı: sahte context değeriyle yalıtılmış sınanır. */
function renderLogin(state: AuthState, signIn = vi.fn(), entry: InitialEntry = '/giris') {
  const value: AuthContextValue = { state, signIn, signOut: vi.fn() }
  render(
    <AuthContext value={value}>
      <MemoryRouter initialEntries={[entry]}>
        <Routes>
          <Route path="/giris" element={<LoginPage />} />
          <Route path="/" element={<p>Ana sayfa</p>} />
          <Route path="/musteriler" element={<p>Müşteriler</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext>,
  )
  return signIn
}

async function fillAndSubmit(username: string, password: string) {
  await userEvent.type(screen.getByLabelText('Kullanıcı adı'), username)
  await userEvent.type(screen.getByLabelText('Şifre'), password)
  await userEvent.click(screen.getByRole('button', { name: 'Giriş yap' }))
}

describe('LoginPage', () => {
  it('S1-5 K2: form, girilen kullanıcı adı ve şifreyle signIn çağırır', async () => {
    const signIn = renderLogin({ status: 'anonymous' }, vi.fn().mockResolvedValue(undefined))

    await fillAndSubmit('ali', 'gizli-1')

    expect(signIn).toHaveBeenCalledWith('ali', 'gizli-1')
  })

  it('gönderim sürerken düğme kilitli ve "Giriş yapılıyor…" yazar (çift gönderim engeli)', async () => {
    renderLogin({ status: 'anonymous' }, vi.fn(() => new Promise<void>(() => {}))) // hiç bitmeyen istek

    await fillAndSubmit('ali', 'gizli-1')

    expect(screen.getByRole('button', { name: 'Giriş yapılıyor…' })).toBeDisabled()
  })

  it('S1-5 K3: hata → sunucunun mesajı gösterilir, şifre temizlenir, kullanıcı adı korunur', async () => {
    renderLogin({ status: 'anonymous' },
      vi.fn().mockRejectedValue(new ApiError(401, 'ACCOUNT_INVALID_CREDENTIALS', 'Kullanıcı adı veya şifre hatalı.')))

    await fillAndSubmit('ali', 'yanlis')

    expect(await screen.findByRole('alert')).toHaveTextContent('Kullanıcı adı veya şifre hatalı.')
    expect(screen.getByLabelText('Şifre')).toHaveValue('')
    expect(screen.getByLabelText('Kullanıcı adı')).toHaveValue('ali')
  })

  it('beklenmeyen (ApiError olmayan) hata → genel mesaj', async () => {
    renderLogin({ status: 'anonymous' }, vi.fn().mockRejectedValue(new Error('boom')))

    await fillAndSubmit('ali', 'gizli-1')

    expect(await screen.findByRole('alert')).toHaveTextContent('Beklenmeyen bir hata oluştu. Tekrar deneyin.')
  })

  it.each([
    ['expired', 'Oturumunuz sona erdi. Lütfen tekrar giriş yapın.'],
    ['disabled', 'Hesabınız pasif. Yöneticinizle görüşün.'],
    ['unavailable', 'Sunucuya ulaşılamadı. Bağlantınızı kontrol edip tekrar deneyin.'],
  ] as const)('S1-5 K4/K6: anonim nedeni "%s" → bilgilendirme mesajı', (reason, message) => {
    renderLogin({ status: 'anonymous', reason })

    expect(screen.getByRole('alert')).toHaveTextContent(message)
  })

  it('S1-5 K6: giriş yapılmışsa hatırlanan sayfaya döner', () => {
    renderLogin({ status: 'authenticated', user: USER }, vi.fn(),
      { pathname: '/giris', state: { from: '/musteriler' } })

    expect(screen.getByText('Müşteriler')).toBeInTheDocument()
  })

  it('giriş yapılmışsa ve hatırlanan sayfa yoksa ana sayfaya döner', () => {
    renderLogin({ status: 'authenticated', user: USER })

    expect(screen.getByText('Ana sayfa')).toBeInTheDocument()
  })

  it.each(['//kotu.com', '/\\kotu.com'])('güvenlik: dış adres "%s" dönüş yolu olarak reddedilir → ana sayfa', (from) => {
    renderLogin({ status: 'authenticated', user: USER }, vi.fn(), { pathname: '/giris', state: { from } })

    expect(screen.getByText('Ana sayfa')).toBeInTheDocument()
  })

  it('kendi isteğiyle çıkan kullanıcıya uyarı gösterilmez', () => {
    renderLogin({ status: 'anonymous', reason: 'signedOut' })

    expect(screen.queryByRole('alert')).not.toBeInTheDocument()
  })
})