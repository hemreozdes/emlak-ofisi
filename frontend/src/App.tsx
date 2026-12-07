import { HealthStatus } from './features/health/HealthStatus'
/**
 * Uygulama düzeni: üstte başlık çubuğu, ortada sayfa içeriği.
 * Sprint 1'de sayfa yönlendirmesi (router) ve giriş kontrolü bu düzenin içine eklenecek.
 */
export default function App() {
  return (
    <div className="min-h-screen bg-slate-50 text-slate-900">
      <header className="border-b border-slate-200 bg-white">
        <div className="mx-auto max-w-5xl px-4 py-4">
          <h1 className="text-xl font-semibold">Emlak Ofisi</h1>
        </div>
      </header>
      <main className="mx-auto max-w-5xl px-4 py-8">
        <HealthStatus />
      </main>
    </div>
  )
}