/**
 * Rota tanımları. Sağlayıcılar (BrowserRouter, AuthProvider) main.tsx'te: App, testte MemoryRouter ile
 * olduğu gibi sınanabilir.
 * /giris herkese açık; geri kalan her şey RequireAuth → AppLayout altında (varsayılan kapalı).
 */
import { Navigate, Route, Routes } from 'react-router'
import { LoginPage } from './features/auth/LoginPage'
import { RequireAuth } from './features/auth/RequireAuth'
import { LOGIN_PATH } from './features/auth/returnPath'
import { HealthStatus } from './features/health/HealthStatus'
import { AppLayout } from './layout/AppLayout'

export default function App() {
  return (
    <Routes>
      <Route path={LOGIN_PATH} element={<LoginPage />} />
      <Route element={<RequireAuth />}>
        <Route element={<AppLayout />}>
          <Route index element={<HealthStatus />} />
        </Route>
      </Route>
      {/* Bilinmeyen adres → ana sayfa (korumalı alan). Gerçek 404 sayfası Sprint 2 backlog. */}
      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  )
}