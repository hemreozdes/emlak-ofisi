/**
 * Oturum durumunun sözleşmesi ve erişim hook'u. Bileşen (AuthProvider) ayrı dosyada:
 * Vite hızlı yenileme kuralı bileşen ve hook'un aynı dosyadan dışa aktarılmasını istemez.
 */
import { createContext, useContext } from 'react'
import type { CurrentUser } from '../../api/auth'

/** Anonim olmanın nedeni; giriş ekranı uygun mesajı seçer. undefined = normal (hiç giriş yapılmamış/çıkış yapılmış). */
export type AnonymousReason = 'expired' | 'disabled' | 'unavailable'

/** Ayırt edici birleşim: "giriş yapmış ama kullanıcı yok" gibi geçersiz bir durum tanımlanamaz. */
export type AuthState =
  | { status: 'loading' }
  | { status: 'anonymous'; reason?: AnonymousReason }
  | { status: 'authenticated'; user: CurrentUser }

export interface AuthContextValue {
  state: AuthState
  /** Giriş + güncel kullanıcı bilgisi. Hata (ApiError) çağırana iletilir; giriş ekranı mesajı gösterir. */
  signIn: (username: string, password: string) => Promise<void>
  /** Çıkış. Başarısızsa durum DEĞİŞMEZ ve hata iletilir (kullanıcı "çıktım" sanmasın). */
  signOut: () => Promise<void>
}

export const AuthContext = createContext<AuthContextValue | null>(null)

/** Oturum durumuna erişim. AuthProvider dışında kullanılırsa açık hata verir (sessiz null yerine). */
export function useAuth(): AuthContextValue {
  const value = useContext(AuthContext)
  if (value === null) {
    throw new Error('useAuth, AuthProvider içinde kullanılmalı.')
  }
  return value
}