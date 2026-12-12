/**
 * Kimlik API sözleşmesi (Indirection): URL'ler, yöntemler ve gövde biçimi yalnızca burada.
 * Giriş form biçiminde gider (Spring formLogin, S1-4 karar A); CSRF ve hata çevirisi http.ts'te.
 */
import { request } from './http'

/** Backend Role enum'u. Birleşim türü: yeni rol eklenince eksik eşlemeler derlemede yakalanır. */
export type Role = 'ADMIN' | 'EMPLOYEE'

/** GET /api/auth/me yanıtı; backend CurrentUserDto ile birebir. */
export interface CurrentUser {
  accountId: number
  employeeId: number
  username: string
  firstName: string
  lastName: string
  role: Role
}

/**
 * Giriş. Başarıda 204 (gövde yok); kullanıcı bilgisi ardından fetchCurrentUser ile alınır (karar: tek kaynak).
 * Hata: ApiError 401 ACCOUNT_INVALID_CREDENTIALS | 403 ACCOUNT_DISABLED | 403 AUTH_CSRF_INVALID | 500 INTERNAL_ERROR.
 * Şifre hiçbir yerde saklanmaz veya loglanmaz; yalnızca istek gövdesine yazılır.
 */
export function login(username: string, password: string): Promise<void> {
  return request('/api/auth/login', {
    method: 'POST',
    body: new URLSearchParams({ username, password }),
  })
}

/** Çıkış: 204. Sunucu oturumu siler ve CSRF token'ını yeniler. */
export function logout(): Promise<void> {
  return request('/api/auth/logout', { method: 'POST' })
}

/** Giriş yapmış kullanıcının güncel bilgisi. Girişsizse ApiError 401 AUTH_UNAUTHENTICATED. */
export function fetchCurrentUser(signal?: AbortSignal): Promise<CurrentUser> {
  return request<CurrentUser>('/api/auth/me', { signal })
}