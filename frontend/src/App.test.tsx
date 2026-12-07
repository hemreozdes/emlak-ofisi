import { describe, expect, it } from 'vitest'
import { render, screen } from '@testing-library/react'
import App from './App'

describe('App', () => {
  it('S0-7: düzen, uygulama başlığını gösterir', () => {
    render(<App />)
    // Kullanıcının gördüğü şeyi sorgular (başlık rolü + metin); CSS sınıfına veya iç yapıya bağlı değil
    expect(screen.getByRole('heading', { name: 'Emlak Ofisi' })).toBeInTheDocument()
  })
})