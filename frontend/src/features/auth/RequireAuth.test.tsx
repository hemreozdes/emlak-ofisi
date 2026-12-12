import { render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes, useLocation } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import type { CurrentUser } from '../../api/auth'
import { AuthContext, type AuthState } from './AuthContext'
import { RequireAuth } from './RequireAuth'

const USER: CurrentUser = {
  accountId: 1, employeeId: 5, username: 'ali', firstName: 'Ali', lastName: 'Yılmaz', role: 'ADMIN',
}

/** /giris'te taşınan router state'ini ekrana yazar. */
function LoginProbe() {
  const location = useLocation()
  return <p>giris state={JSON.stringify(location.state)}</p>
}

function renderAt(state: AuthState, entry: string) {
  render(
    <AuthContext value={{ state, signIn: vi.fn(), signOut: vi.fn() }}>
      <MemoryRouter initialEntries={[entry]}>
        <Routes>
          <Route path="/giris" element={<LoginProbe />} />
          <Route element={<RequireAuth />}>
            <Route path="/musteriler" element={<p>Müşteriler</p>} />
          </Route>
        </Routes>
      </MemoryRouter>
    </AuthContext>,
  )
}

describe('RequireAuth', () => {
  it('oturum durumu belli değilken yönlendirmez, bekler', () => {
    renderAt({ status: 'loading' }, '/musteriler')

    expect(screen.getByText('Yükleniyor…')).toBeInTheDocument()
  })

  it('S1-5 K2: giriş yapılmışsa korumalı sayfayı gösterir', () => {
    renderAt({ status: 'authenticated', user: USER }, '/musteriler')

    expect(screen.getByText('Müşteriler')).toBeInTheDocument()
  })

  it('S1-5 K1: girişsiz doğrudan bağlantı → /giris, kaldığı sayfa (sorgu dahil) taşınır', () => {
    renderAt({ status: 'anonymous' }, '/musteriler?sayfa=2')

    expect(screen.getByText('giris state={"from":"/musteriler?sayfa=2"}')).toBeInTheDocument()
  })

  it('S1-5 K6: oturum düştüyse → /giris, kaldığı sayfa taşınır', () => {
    renderAt({ status: 'anonymous', reason: 'expired' }, '/musteriler')

    expect(screen.getByText('giris state={"from":"/musteriler"}')).toBeInTheDocument()
  })

  it('S1-5 K5: kullanıcı kendisi çıktıysa → /giris, kaldığı sayfa TAŞINMAZ', () => {
    renderAt({ status: 'anonymous', reason: 'signedOut' }, '/musteriler')

    expect(screen.getByText('giris state=null')).toBeInTheDocument()
  })
})