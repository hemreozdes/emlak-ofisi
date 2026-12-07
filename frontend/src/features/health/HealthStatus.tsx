import { useEffect, useState } from 'react'
import { fetchHealth, type HealthResult } from '../../api/health'

/** Ekranın olası durumları: istek sürerken "loading", sonra üç sonuçtan biri. */
type ViewState = { kind: 'loading' } | HealthResult

interface StatusView {
  icon: string        // görsel destek; anlamı tek başına taşımaz (aria-hidden)
  title: string       // durumun asıl anlatımı: renk körü ve ekran okuyucu kullanıcıları için
  description: string
  className: string   // Tailwind sınıfları TAM metin olarak yazılır: Tailwind kaynak kodu tarar, parça birleştirmeyi göremez
}

/**
 * Durum → görünüm eşlemesi. Record<..., ...> tipi her durumun burada tanımlı olmasını zorunlu kılar;
 * yeni bir durum eklenip burası unutulursa derleme hatası alınır.
 */
const VIEWS: Record<ViewState['kind'], StatusView> = {
  loading: {
    icon: '…',
    title: 'Kontrol ediliyor…',
    description: 'Sunucuya bağlanılıyor.',
    className: 'border-slate-200 bg-white text-slate-700',
  },
  up: {
    icon: '✓',
    title: 'Sistem çalışıyor',
    description: 'Sunucu ve veritabanı yanıt veriyor.',
    className: 'border-green-200 bg-green-50 text-green-800',
  },
  down: {
    icon: '⚠',
    title: 'Sistem sorunlu',
    description: 'Sunucu yanıt veriyor ancak bir bileşeni çalışmıyor.',
    className: 'border-amber-200 bg-amber-50 text-amber-800',
  },
  unreachable: {
    icon: '✕',
    title: 'Sunucuya bağlanılamıyor',
    description: 'Ağ bağlantınızı kontrol edip yeniden deneyin.',
    className: 'border-red-200 bg-red-50 text-red-800',
  },
}

/**
 * Saat her zaman ofis saat dilimiyle gösterilir (kısıt 9). Tarayıcının veya test ortamının
 * saat dilimine bırakılmaz: Node süreci UTC'de çalışıyor (S0-2 gözlemi), kullanıcı başka bir dilimde olabilir.
 */
const OFFICE_TIME = new Intl.DateTimeFormat('tr-TR', {
  hour: '2-digit',
  minute: '2-digit',
  timeZone: 'Europe/Istanbul',
})

interface HealthStatusProps {
  /** Sağlık kontrolü fonksiyonu. Varsayılanı gerçek API çağrısı; testlerde sahtesi verilir (bağımlılık dışarıdan). */
  check?: () => Promise<HealthResult>
}

/** Backend'in sağlık durumunu gösteren kart. Açılışta bir kez kontrol eder; otomatik yenileme yok (onaylanan karar). */
export function HealthStatus({ check = fetchHealth }: HealthStatusProps) {
  const [state, setState] = useState<ViewState>({ kind: 'loading' })

  useEffect(() => {
    let cancelled = false
    void check().then((result) => {
      if (!cancelled) setState(result) // bileşen ekrandan kalktıysa eski sonucu yazma
    })
    return () => {
      cancelled = true // React StrictMode'da efekt geliştirmede iki kez çalışır; ilkinin sonucu yok sayılır
    }
  }, [check])

  async function handleRetry() {
    setState({ kind: 'loading' }) // düğme pasifleşir: çift tıklama ikinci istek atamaz
    setState(await check())
  }

  const view = VIEWS[state.kind]

  return (
    <section aria-labelledby="health-heading" className="max-w-md">
      <h2 id="health-heading" className="mb-3 text-sm font-medium text-slate-500">
        Sistem durumu
      </h2>
      {/* role="status" + aria-live: durum değişince ekran okuyucu kullanıcıya okur */}
      <div role="status" aria-live="polite" className={`rounded-lg border p-4 ${view.className}`}>
        <p className="flex items-center gap-2 text-lg font-semibold">
          <span aria-hidden="true">{view.icon}</span>
          {view.title}
        </p>
        <p className="mt-1 text-sm">{view.description}</p>
        {state.kind !== 'loading' && (
          <p className="mt-2 text-xs opacity-75">Son kontrol: {OFFICE_TIME.format(state.checkedAt)}</p>
        )}
      </div>
      <button
        type="button"
        onClick={() => void handleRetry()}
        disabled={state.kind === 'loading'}
        className="mt-3 rounded-md bg-slate-900 px-3 py-1.5 text-sm font-medium text-white hover:bg-slate-700 disabled:opacity-50"
      >
        Yeniden dene
      </button>
    </section>
  )
}