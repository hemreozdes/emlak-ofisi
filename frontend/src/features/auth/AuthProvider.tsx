/**
 * Oturum durumunun tek sahibi (Information Expert). Açılışta /me ile durumu öğrenir, http.ts'in
 * "oturum düştü" bildirimini dinler, giriş/çıkış işlemlerini yürütür.
 */
import { useCallback, useEffect, useMemo, useState, type ReactNode } from 'react'
import { fetchCurrentUser, login, logout } from '../../api/auth'
import { ApiError, onUnauthorized } from '../../api/http'
import { AuthContext, type AnonymousReason, type AuthState } from './AuthContext'

/** Açılıştaki /me hatasını anonim nedenine çevirir. 401 = hiç giriş yapılmamış (normal, neden yok). */
function reasonFor(error: unknown): AnonymousReason | undefined {
  if (error instanceof ApiError) {
    if (error.code === 'ACCOUNT_DISABLED') {
      return 'disabled'
    }
    if (error.status === 401) {
      return undefined
    }
  }
  return 'unavailable' // ağ hatası, 500 vb.: giriş ekranı "sunucuya ulaşılamadı" der
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<AuthState>({ status: 'loading' })

  // Açılış: oturum var mı? StrictMode'da etki iki kez çalışır; ilk istek iptal edilir, durum bir kez yazılır.
  useEffect(() => {
    const controller = new AbortController()
    fetchCurrentUser(controller.signal)
      .then((user) => setState({ status: 'authenticated', user }))
      .catch((error: unknown) => {
        if (controller.signal.aborted) {
          return
        }
        setState({ status: 'anonymous', reason: reasonFor(error) })
      })
    return () => controller.abort()
  }, [])

  // Oturum düştü (herhangi bir API 401 AUTH_UNAUTHENTICATED): yalnızca giriş yapmışken anlamlı.
  useEffect(
    () =>
      onUnauthorized(() => {
        setState((previous) =>
          previous.status === 'authenticated' ? { status: 'anonymous', reason: 'expired' } : previous,
        )
      }),
    [],
  )

  const signIn = useCallback(async (username: string, password: string): Promise<void> => {
    await login(username, password)
    const user = await fetchCurrentUser() // tek kaynak: kullanıcı bilgisi her zaman /me'den
    setState({ status: 'authenticated', user })
  }, [])

  const signOut = useCallback(async (): Promise<void> => {
    await logout() // hata → durum değişmez, çağıran "çıkış yapılamadı" gösterir
    setState({ status: 'anonymous', reason: 'signedOut' })
  }, [])

  const value = useMemo(() => ({ state, signIn, signOut }), [state, signIn, signOut])

  return <AuthContext value={value}>{children}</AuthContext>
}