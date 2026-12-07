import { afterEach, describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import App from './App'

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('App', () => {
  it('S0-7: düzen başlığı ve sağlık kartını gösterir (gerçek fetchHealth bağlantısıyla)', async () => {
    // App, HealthStatus'u varsayılan (gerçek) fetchHealth ile kullanır; yalnızca ağ katmanı taklit edilir
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(
      new Response('{"status":"UP"}', { status: 200, headers: { 'Content-Type': 'application/json' } }),
    ))

    render(<App />)

    expect(screen.getByRole('heading', { name: 'Emlak Ofisi' })).toBeInTheDocument()
    expect(await screen.findByText('Sistem çalışıyor')).toBeInTheDocument()
  })
})