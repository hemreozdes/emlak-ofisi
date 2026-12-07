/**
 * Backend sağlık ucu çağrısı. Ekran bileşeninden bağımsızdır (ağ ayrıntısını yalnızca bu dosya bilir);
 * bileşen yalnızca sonuç türünü görür. Sprint 1'deki api/auth.ts aynı kalıbı izleyecek.
 */

/** Sağlık kontrolünün üç olası sonucu. "kind" alanı sonucu ayırt eder (discriminated union). */
export type HealthResult =
  | { kind: 'up'; checkedAt: Date }           // sunucu çalışıyor
  | { kind: 'down'; checkedAt: Date }         // sunucuya ulaşıldı ama sağlıklı değil (ör. veritabanı kapalı)
  | { kind: 'unreachable'; checkedAt: Date }  // sunucuya ulaşılamadı (ağ hatası, zaman aşımı, beklenmeyen yanıt)

/** Bu süreden uzun süren istek iptal edilir; sayfa sonsuza kadar "kontrol ediliyor" durumunda kalmaz. */
export const HEALTH_TIMEOUT_MS = 5000

/**
 * Sağlık ucunu çağırır. Hiçbir zaman hata fırlatmaz; her durum bir HealthResult olarak döner.
 *
 * @param timeoutMs zaman aşımı (testlerde kısaltılabilir)
 * @param now       "şimdi"nin kaynağı; testte sabit bir zaman verilebilsin diye dışarıdan alınır (backend'deki R7 ile aynı ilke)
 */
export async function fetchHealth(
  timeoutMs: number = HEALTH_TIMEOUT_MS,
  now: () => Date = () => new Date(),
): Promise<HealthResult> {
  const controller = new AbortController()
  const timer = setTimeout(() => controller.abort(), timeoutMs) // süre dolunca isteği iptal et
  try {
    // Göreli adres: üretimde aynı origin, geliştirmede Vite proxy ile çalışır
    const response = await fetch('/actuator/health', {
      signal: controller.signal,
      headers: { Accept: 'application/json' },
    })
    const status = await readHealthStatus(response)
    if (import.meta.env.DEV) {
      console.debug('[health] yanıt', response.status, status) // yalnızca geliştirmede
    }
    if (status === 'UP') return { kind: 'up', checkedAt: now() }
    if (status !== null) return { kind: 'down', checkedAt: now() } // DOWN, OUT_OF_SERVICE, UNKNOWN
    return { kind: 'unreachable', checkedAt: now() }                // sağlık JSON'u değil (ör. proxy hatası)
  } catch (error) {
    if (import.meta.env.DEV) {
      console.debug('[health] erişilemedi', error) // ağ hatası veya zaman aşımı (AbortError)
    }
    return { kind: 'unreachable', checkedAt: now() }
  } finally {
    clearTimeout(timer) // yanıt erken geldiyse zamanlayıcı boşta kalmasın
  }
}

/** Gövdedeki "status" alanını okur. Gövde JSON değilse veya alan yoksa null döner (HTTP koduna güvenilmez). */
async function readHealthStatus(response: Response): Promise<string | null> {
  try {
    const body: unknown = await response.json()
    if (typeof body === 'object' && body !== null && 'status' in body && typeof body.status === 'string') {
      return body.status
    }
    return null
  } catch {
    return null // JSON değil (ör. düz metin veya HTML hata sayfası)
  }
}