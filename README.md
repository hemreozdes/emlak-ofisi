# Emlak Ofisi Yönetim Paneli

Tek bir emlak ofisinin günlük operasyonunu toplantı merkezli yöneten panel:
aksiyon ve karar takibi, müşteri/portföy tarihçe notları, yönetici için canlı özet.

> **Durum:** Sprint 0 — proje iskeleti.

## Teknoloji
- **Backend:** Java 21, Spring Boot 4.2, Spring Security, Spring Data JPA, Flyway, PostgreSQL 18
- **Frontend:** React 19, Vite 8, TypeScript, Tailwind CSS
- **Test:** JUnit 6, Testcontainers, ArchUnit, Vitest, Testing Library

## Mimari
Modüler monolit: tek JAR, modüller arası erişim yalnızca public facade ve DTO üzerinden.
Kurallar ArchUnit testleriyle otomatik denetlenir (`ArchitectureRules`).
React arayüzü derlenip aynı JAR'ın içinden servis edilir (aynı origin).

| Modül | Sorumluluk |
|---|---|
| `employee` | Çalışan kayıtları |
| `identity` | Hesap, giriş, oturum |
| `customer` | Müşteri referansı ve notları |
| `portfolio` | Portföy referansı ve notları |
| `followup` | Aksiyon, karar ve özet sayımlar |
| `meeting` | Toplantı kaydı ve arşiv |

## Gereksinimler
- JDK 21
- PostgreSQL 18 (yerel geliştirme)
- Docker — testler için **çalışıyor olmalı** (Testcontainers gerçek PostgreSQL başlatır)
- Node.js 24 — yalnızca arayüz geliştirirken (Maven derlemesi kendi Node'unu indirir)

## Yerel kurulum (bir kez)
1. PostgreSQL'de uygulama kullanıcısı ve veritabanı (süper kullanıcı **değil**):
   ```sql
   CREATE ROLE emlak LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE PASSWORD '<sifre>';
   CREATE DATABASE emlak_ofisi_dev OWNER emlak;
   ```
2. Ortam değişkenleri: `.env.example` dosyasını `.env` olarak kopyalayın ve şifreyi yazın.
   Değerleri tırnak içine **almayın**; `.env` repoya girmez.
   İlk açılışta yerel veritabanında yönetici yoksa `ADMIN_*` değişkenleri de doldurulmalıdır; yönetici oluştuktan sonra `ADMIN_PASSWORD` silinebilir.

3. Ortam kontrolü (her çalışma oturumunun başında):
   ```powershell
   powershell -ExecutionPolicy Bypass -File scripts\check-env.ps1
   ```
   Her satır `[OK]` olmalı; `[HATA]` varsa çıkış kodu 1 olur. `-ExecutionPolicy Bypass` yalnızca bu komut için geçerlidir.

## Çalıştırma
```powershell
.\mvnw.cmd spring-boot:run          # arayüzü derler, uygulamayı http://localhost:8080 adresinde açar
```
`.env` proje kökünden okunur; uygulamayı başka bir klasörden başlatırsanız bulunamaz.

**Arayüz geliştirme** (anlık yenileme ile):
```powershell
.\mvnw.cmd spring-boot:run          # 1. terminal: backend (8080)
cd frontend; npm run dev            # 2. terminal: http://localhost:5173 — /api istekleri 8080'e iletilir
```

## Testler
```powershell
.\mvnw.cmd verify                   # backend + arayüz testleri, mimari kurallar (Docker açık olmalı)
cd frontend; npm test               # yalnızca arayüz testleri
```

## Çalışma kuralları
- `main` korumalıdır; her değişiklik pull request ile ve CI yeşilken girer.
- Dal adı: `s<sprint>-<story>-<konu>` (örn. `s0-8-database`).
- Commit mesajı story numarasıyla başlar (örn. `S0-8: ...`).
- `.env` proje kökünden okunur; uygulamayı başka bir klasörden başlatırsanız bulunamaz.
- `DB_URL`, `DB_USERNAME` veya `DB_PASSWORD` eksikse uygulama açılışta durur ve eksik değişkenlerin adlarını yazar.