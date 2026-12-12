/**
 * Korumalı rota kapısı (layout route): giriş yapılmamışsa /giris'e yönlendirir, yapılmışsa alt rotaları (Outlet) gösterir.
 * "Kaldığı sayfa" router state'inde taşınır (URL'de değil); kullanıcı kendisi çıktıysa taşınmaz (signedOut).
 */
import { Navigate, Outlet, useLocation } from 'react-router'
import { useAuth } from './AuthContext'
import { LOGIN_PATH, type ReturnState } from './returnPath'

export function RequireAuth() {
  const { state } = useAuth()
  const location = useLocation()

  if (state.status === 'loading') {
    return <p className="p-8 text-center text-slate-500">Yükleniyor…</p> // erken yönlendirme yok: /me cevabı beklenir
  }

  if (state.status === 'anonymous') {
    if (state.reason === 'signedOut') {
      return <Navigate to={LOGIN_PATH} replace />
    }
    const returnState: ReturnState = { from: location.pathname + location.search + location.hash }
    return <Navigate to={LOGIN_PATH} replace state={returnState} />
  }

  return <Outlet />
}