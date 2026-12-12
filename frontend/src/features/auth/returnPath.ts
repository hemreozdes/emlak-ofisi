/**
 * Giriş sonrası dönüş adresi sözleşmesi. RequireAuth yazar, LoginPage okur (tek kaynak).
 * Adres URL'de değil router state'inde taşınır; yine de savunma olarak yalnızca uygulama içi yol kabul edilir
 * (open redirect: "//kotu.com" ve "/\kotu.com" tarayıcıda başka siteye gider).
 */

export const LOGIN_PATH = '/giris'

/** RequireAuth'un giriş sayfasına taşıdığı state. */
export interface ReturnState {
  from: string
}

/** Router state'inden güvenli dönüş yolu; geçersiz/eksikse ana sayfa. */
export function returnPathFrom(state: unknown): string {
  if (typeof state === 'object' && state !== null && 'from' in state) {
    const from = (state as { from: unknown }).from
    if (
      typeof from === 'string' &&
      from.startsWith('/') &&
      !from.startsWith('//') &&
      !from.startsWith('/\\') &&
      from !== LOGIN_PATH
    ) {
      return from
    }
  }
  return '/'
}