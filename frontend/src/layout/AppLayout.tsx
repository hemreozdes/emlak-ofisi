/**
 * Oturumlu düzen: üst bar (uygulama adı, kullanıcı, rol, çıkış) + sayfa içeriği (Outlet).
 * Menü, ilk gerçek ekranla Sprint 2'de eklenecek (karar: boş menü yok).
 */
import { useState } from 'react'
import { Outlet } from 'react-router'
import type { Role } from '../api/auth'
import { useAuth } from '../features/auth/AuthContext'

/** Birleşim türü: yeni rol eklenince bu eşleme derlemede hata verir (eksik kalmaz). */
const ROLE_LABELS: Record<Role, string> = {
  ADMIN: 'Yönetici',
  EMPLOYEE: 'Çalışan',
}

export function AppLayout() {
  const { state, signOut } = useAuth()
  const [signingOut, setSigningOut] = useState(false)
  const [logoutError, setLogoutError] = useState<string | null>(null)

  if (state.status !== 'authenticated') {
    return null // RequireAuth bu durumda buraya hiç gelmez; tür daraltması için
  }
  const { user } = state

  async function handleSignOut() {
    setSigningOut(true)
    setLogoutError(null)
    try {
      await signOut() // başarı: RequireAuth /giris'e yönlendirir
    } catch {
      // Oturum sunucuda açık kalabilir: kullanıcı "çıktım" sanıp ayrılmasın
      setLogoutError('Çıkış yapılamadı. Lütfen tekrar deneyin.')
    } finally {
      setSigningOut(false)
    }
  }

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-4 py-4">
          <h1 className="text-xl font-semibold">Emlak Ofisi</h1>
          <div className="flex items-center gap-3 text-sm">
            <span>
              {user.firstName} {user.lastName}
            </span>
            <span className="rounded bg-slate-100 px-2 py-0.5 text-slate-600">{ROLE_LABELS[user.role]}</span>
            <button
              type="button"
              onClick={() => void handleSignOut()}
              disabled={signingOut}
              className="rounded border border-slate-300 px-3 py-1 disabled:opacity-60"
            >
              {signingOut ? 'Çıkış yapılıyor…' : 'Çıkış yap'}
            </button>
          </div>
        </div>
        {logoutError && (
          <p role="alert" className="mx-auto max-w-5xl px-4 pb-3 text-sm text-red-700">
            {logoutError}
          </p>
        )}
      </header>
      <main className="mx-auto max-w-5xl px-4 py-8">
        <Outlet />
      </main>
    </div>
  )
}