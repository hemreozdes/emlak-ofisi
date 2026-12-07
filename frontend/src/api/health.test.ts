import { afterEach, describe, expect, it, vi } from 'vitest'
import { fetchHealth, HEALTH_TIMEOUT_MS } from './health'

/** Testte kullanılan sabit "şimdi": sonuçların hangi zamanla damgalandığını doğrulayabilmek için. */
const FIXED_NOW = new Date('2026-12-07T16:42:00Z')
const fixedNow = () => FIXED_NOW

/** Verilen gövde ve durum koduyla sahte bir fetch yanıtı döner. */
function stubFetchResponse(body: string, status: number) {
  const fetchMock = vi.fn().mockResolvedValue(
    new Response(body, { status, headers: { 'Content-Type': 'application/json' } }),
  )
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

afterEach(() => {
  vi.unstubAllGlobals() // sahte fetch bir sonraki teste sızmasın
  vi.useRealTimers()
})

describe('fetchHealth', () => {
  it('S0-7 K1: UP yanıtı "up" döner ve doğru adresi çağırır', async () => {
    const fetchMock = stubFetchResponse('{"status":"UP"}', 200)

    const result = await fetchHealth(HEALTH_TIMEOUT_MS, fixedNow)

    expect(result).toEqual({ kind: 'up', checkedAt: FIXED_NOW })
    expect(fetchMock).toHaveBeenCalledWith('/actuator/health', expect.anything())
  })

  it('S0-7 K2: 503 + DOWN yanıtı "down" döner (HTTP koduna değil gövdeye bakılır)', async () => {
    stubFetchResponse('{"status":"DOWN"}', 503)

    expect(await fetchHealth(HEALTH_TIMEOUT_MS, fixedNow)).toEqual({ kind: 'down', checkedAt: FIXED_NOW })
  })

  it('S0-7 K3: ağ hatası "unreachable" döner, hata fırlatmaz', async () => {
    vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new TypeError('Failed to fetch')))

    expect(await fetchHealth(HEALTH_TIMEOUT_MS, fixedNow)).toEqual({ kind: 'unreachable', checkedAt: FIXED_NOW })
  })

  it('S0-7 K3: sağlık JSON\'u olmayan yanıt (ör. proxy hatası) "unreachable" döner', async () => {
    stubFetchResponse('Internal Server Error', 500) // düz metin: JSON olarak okunamaz

    expect(await fetchHealth(HEALTH_TIMEOUT_MS, fixedNow)).toEqual({ kind: 'unreachable', checkedAt: FIXED_NOW })
  })

  it('S0-7 K3: yanıt vermeyen sunucu zaman aşımında iptal edilir ve "unreachable" döner', async () => {
    vi.useFakeTimers() // 5 saniyeyi gerçekten beklemeden ileri sarmak için
    let receivedSignal: AbortSignal | undefined
    // Hiç yanıt vermeyen sunucu: yalnızca iptal sinyali gelince hata ile biter (gerçek fetch'in davranışı)
    vi.stubGlobal('fetch', vi.fn((_url: string, init: RequestInit) => {
      receivedSignal = init.signal ?? undefined
      return new Promise((_resolve, reject) => {
        init.signal?.addEventListener('abort', () => reject(new DOMException('Aborted', 'AbortError')))
      })
    }))

    const pending = fetchHealth(HEALTH_TIMEOUT_MS, fixedNow)
    await vi.advanceTimersByTimeAsync(HEALTH_TIMEOUT_MS) // saati 5 saniye ileri sar

    expect(await pending).toEqual({ kind: 'unreachable', checkedAt: FIXED_NOW })
    expect(receivedSignal?.aborted).toBe(true) // istek gerçekten iptal edildi (arka planda asılı kalmadı)
  })
})