import { describe, expect, it, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { HealthStatus } from './HealthStatus'
import type { HealthResult } from '../../api/health'

/** 16:42 UTC = 19:42 İstanbul. Test ortamı (Node) UTC'de çalıştığı için saat dilimi dönüşümünü de kanıtlar. */
const CHECKED_AT = new Date('2026-12-07T16:42:00Z')

describe('HealthStatus', () => {
  it('S0-7: istek sürerken "Kontrol ediliyor" gösterir ve düğme pasiftir', () => {
    const neverResolves = vi.fn(() => new Promise<HealthResult>(() => {})) // hiç bitmeyen istek

    render(<HealthStatus check={neverResolves} />)

    expect(screen.getByRole('status')).toHaveTextContent('Kontrol ediliyor…')
    expect(screen.getByRole('button', { name: 'Yeniden dene' })).toBeDisabled()
  })

  it('S0-7 K1: "up" sonucu "Sistem çalışıyor" ve İstanbul saatiyle son kontrolü gösterir', async () => {
    render(<HealthStatus check={() => Promise.resolve({ kind: 'up', checkedAt: CHECKED_AT })} />)

    expect(await screen.findByText('Sistem çalışıyor')).toBeInTheDocument()
    expect(screen.getByRole('status')).toHaveTextContent('Son kontrol: 19:42') // UTC 16:42 değil
  })

  it('S0-7 K2: "down" sonucu "Sistem sorunlu" gösterir', async () => {
    render(<HealthStatus check={() => Promise.resolve({ kind: 'down', checkedAt: CHECKED_AT })} />)

    expect(await screen.findByText('Sistem sorunlu')).toBeInTheDocument()
  })

  it('S0-7 K3: "unreachable" sonucu "Sunucuya bağlanılamıyor" gösterir', async () => {
    render(<HealthStatus check={() => Promise.resolve({ kind: 'unreachable', checkedAt: CHECKED_AT })} />)

    expect(await screen.findByText('Sunucuya bağlanılamıyor')).toBeInTheDocument()
  })

  it('S0-7 K4: "Yeniden dene" yeni kontrol yapar ve ekranı günceller', async () => {
    const user = userEvent.setup()
    const check = vi.fn<() => Promise<HealthResult>>()
      .mockResolvedValueOnce({ kind: 'unreachable', checkedAt: CHECKED_AT }) // ilk açılış: sunucu yok
      .mockResolvedValueOnce({ kind: 'up', checkedAt: CHECKED_AT })          // yeniden deneme: sunucu geldi

    render(<HealthStatus check={check} />)
    expect(await screen.findByText('Sunucuya bağlanılamıyor')).toBeInTheDocument()

    await user.click(screen.getByRole('button', { name: 'Yeniden dene' }))

    expect(await screen.findByText('Sistem çalışıyor')).toBeInTheDocument()
    expect(check).toHaveBeenCalledTimes(2)
  })
})