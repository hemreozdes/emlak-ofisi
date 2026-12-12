/**
 * Giriş ekranı (/giris). Karar mantığı AuthProvider'da; bu bileşen yalnızca formu ve mesajları yönetir.
 * Kullanılabilirlik: etiketli alanlar, tarayıcı/parola yöneticisi uyumlu autocomplete, gönderimde kilit,
 * ekran okuyucuya duyurulan hata (role="alert"). Güvenlik: başarısız denemede şifre alanı temizlenir.
 */
import { useState } from 'react'
import { Navigate, useLocation } from 'react-router'
import { ApiError } from '../../api/http'
import { useAuth, type AnonymousReason } from './AuthContext'
import { returnPathFrom } from './returnPath'

/** Anonim nedenine göre bilgilendirme (hiç giriş yapılmamışsa mesaj yok). */
/** null: mesaj gösterilmez (kullanıcı kendisi çıktı, uyarılacak bir durum yok). */
const REASON_MESSAGES: Record<AnonymousReason, string | null> = {
  expired: 'Oturumunuz sona erdi. Lütfen tekrar giriş yapın.',
  disabled: 'Hesabınız pasif. Yöneticinizle görüşün.',
  unavailable: 'Sunucuya ulaşılamadı. Bağlantınızı kontrol edip tekrar deneyin.',
  signedOut: null,
}

export function LoginPage() {
  const { state, signIn } = useAuth()
  const location = useLocation()
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  // Giriş yapılmışsa (başarılı gönderim dahil) hatırlanan sayfaya; geçmişte /giris kalmasın diye replace
  if (state.status === 'authenticated') {
    return <Navigate to={returnPathFrom(location.state)} replace />
  }

  async function handleSubmit(event: { preventDefault(): void }) {
    event.preventDefault()
    if (submitting) {
      return // çift gönderim engeli
    }
    setSubmitting(true)
    setError(null)
    try {
      await signIn(username, password)
      // başarı: durum authenticated olur, yukarıdaki Navigate yönlendirir (tek yol)
    } catch (caught) {
      setError(caught instanceof ApiError ? caught.detail : 'Beklenmeyen bir hata oluştu. Tekrar deneyin.')
      setPassword('') // şifre ekranda/bellekte tutulmaz; kullanıcı adı korunur
    } finally {
      setSubmitting(false)
    }
  }

  if (state.status === 'loading') {
    return <p className="p-8 text-center text-slate-500">Yükleniyor…</p>
  }

  const notice = error ?? (state.reason ? REASON_MESSAGES[state.reason] : null)

  return (
    <main className="flex min-h-screen items-center justify-center bg-slate-50 p-4">
      <form
        onSubmit={(event) => void handleSubmit(event)}
        className="w-full max-w-sm space-y-4 rounded-lg bg-white p-6 shadow"
        noValidate={false}
      >
        <h1 className="text-xl font-semibold text-slate-800">Emlak Ofisi · Giriş</h1>

        {notice && (
          <p role="alert" className="rounded border border-red-200 bg-red-50 p-2 text-sm text-red-700">
            {notice}
          </p>
        )}

        <div className="space-y-1">
          <label htmlFor="username" className="block text-sm text-slate-700">Kullanıcı adı</label>
          <input
            id="username"
            name="username"
            autoComplete="username"
            autoFocus
            required
            value={username}
            onChange={(event) => setUsername(event.target.value)}
            className="w-full rounded border border-slate-300 px-3 py-2"
          />
        </div>

        <div className="space-y-1">
          <label htmlFor="password" className="block text-sm text-slate-700">Şifre</label>
          <input
            id="password"
            name="password"
            type="password"
            autoComplete="current-password"
            required
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            className="w-full rounded border border-slate-300 px-3 py-2"
          />
        </div>

        <button
          type="submit"
          disabled={submitting}
          className="w-full rounded bg-slate-800 px-3 py-2 text-white disabled:opacity-60"
        >
          {submitting ? 'Giriş yapılıyor…' : 'Giriş yap'}
        </button>
      </form>
    </main>
  )
}