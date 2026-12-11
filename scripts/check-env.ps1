<#
  Emlak Ofisi - ortam kontrol betigi (S1-1, Sprint 0 retro aksiyonu)
  Amac: Calisma oturumunun basinda gelistirme ortaminin hazir oldugunu tek komutla dogrulamak.
  Calistirma (proje kokunden):
      powershell -ExecutionPolicy Bypass -File scripts\check-env.ps1
      powershell -ExecutionPolicy Bypass -File scripts\check-env.ps1 -EnvFile .env.deneme
  Cikis kodu: herhangi bir [HATA] varsa 1, yoksa 0.
  Guvenlik: DB_PASSWORD hicbir zaman ekrana yazilmaz; psql'e yalnizca bu surec icinde PGPASSWORD ile verilir.
#>
param(
    [string]$EnvFile = '.env'   # test senaryolari icin farkli bir dosya verilebilir; gercek .env'e dokunmadan
)

# Not: $ErrorActionPreference = 'Stop' bilerek KULLANILMIYOR. PowerShell 5.1'de, stderr'e yazan
# programlarin (java -version gibi) ciktisi 2>&1 ile yakalaninca kendiliginden hata firlatiliyor.

$script:failureCount = 0
$requiredKeys = @('DB_URL', 'DB_USERNAME', 'DB_PASSWORD')

# Tek bir kontrol sonucunu renkli ve sabit bicimde yazar; HATA sayisini tutar.
function Write-Result([string]$status, [string]$message) {
    $colors = @{ 'OK' = 'Green'; 'UYARI' = 'Yellow'; 'HATA' = 'Red'; 'ATLANDI' = 'DarkGray' }
    Write-Host ('[{0}] {1}' -f $status, $message) -ForegroundColor $colors[$status]
    if ($status -eq 'HATA') { $script:failureCount++ }
}

# .env dosyasini KEY=VALUE olarak okur. Java properties ile ayni kural: degerin basindaki bosluk atilir,
# sonundaki bosluk degerin parcasidir (uygulama ne goruyorsa betik de onu gorsun).
function Read-EnvFile([string]$path) {
    $values = @{}
    foreach ($line in Get-Content -LiteralPath $path -Encoding UTF8) {
        $content = $line.TrimStart()
        if ($content -eq '' -or $content.StartsWith('#')) { continue }   # bos satir veya yorum
        $separator = $content.IndexOf('=')
        if ($separator -lt 1) { continue }                               # KEY=VALUE degil
        $key = $content.Substring(0, $separator).Trim()
        $values[$key] = $content.Substring($separator + 1).TrimStart()
    }
    return $values
}

# --- 1) JDK 21: mvnw ile ayni java'yi kontrol eder (JAVA_HOME tanimliysa onu, degilse PATH'tekini) ---
function Test-Jdk {
    $java = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\java.exe' } else { 'java' }
    if (-not (Get-Command $java -ErrorAction SilentlyContinue)) {
        Write-Result 'HATA' 'JDK: java bulunamadi (JAVA_HOME veya PATH)'
        return
    }
    $output = (& $java -version 2>&1 | Out-String)   # java surumu stderr'e yazar
    if ($output -match 'version "(\d+)[^"]*"') {
        $major = [int]$Matches[1]
        if ($major -eq 21) { Write-Result 'OK' 'JDK 21' }
        else { Write-Result 'HATA' "JDK: surum $major bulundu, 21 bekleniyor" }
    } else {
        Write-Result 'HATA' 'JDK: surum okunamadi'
    }
}

# --- 2) Docker: Testcontainers icin Docker motoru calisiyor olmali ---
function Test-Docker {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        Write-Result 'HATA' 'Docker: docker komutu bulunamadi'
        return
    }
    $serverVersion = & docker info --format '{{.ServerVersion}}' 2>$null
    if ($LASTEXITCODE -eq 0 -and $serverVersion) { Write-Result 'OK' "Docker calisiyor (motor $serverVersion)" }
    else { Write-Result 'HATA' 'Docker: motor calismiyor (Docker Desktop acik mi?) - testler icin gerekli' }
}

# --- 3) .env: dosya var ve uc degisken dolu. Degerleri dondurur (PostgreSQL kontrolu icin) ---
function Test-EnvFile {
    if (-not (Test-Path -LiteralPath $EnvFile -PathType Leaf)) {
        Write-Result 'HATA' "${EnvFile}: dosya yok (.env.example'dan kopyalayin)"
        return $null
    }
    $values = Read-EnvFile $EnvFile
    $missing = @($requiredKeys | Where-Object { -not $values[$_] })
    if ($missing.Count -gt 0) {
        Write-Result 'HATA' ("${EnvFile}: eksik veya bos: " + ($missing -join ', '))
        return $null
    }
    Write-Result 'OK' ("${EnvFile}: " + ($requiredKeys -join ', ') + ' tanimli')   # yalnizca adlar, degerler yazilmaz
    return $values
}

# --- 4) .gitignore: gercek sirlarin bulundugu dosya Git disinda kalmali ---
function Test-GitIgnore {
    if (-not (Get-Command git -ErrorAction SilentlyContinue)) {
        Write-Result 'HATA' 'Git: git komutu bulunamadi'
        return
    }
    & git check-ignore -q -- $EnvFile 2>$null   # dosyanin var olmasi gerekmez; kurala bakar
    if ($LASTEXITCODE -eq 0) { Write-Result 'OK' ".gitignore: $EnvFile disarida tutuluyor" }
    else { Write-Result 'HATA' ".gitignore: $EnvFile DISLANMIYOR - sir sizintisi riski" }
}

# --- 5) PostgreSQL: .env bilgileriyle baglanir; hem sifreyi hem surumu (18) dogrular ---
function Test-PostgreSql($envValues) {
    if ($null -eq $envValues) {
        Write-Result 'ATLANDI' 'PostgreSQL: .env gecersiz oldugu icin kontrol edilmedi'
        return
    }
    if ($envValues['DB_URL'] -notmatch '^jdbc:postgresql://([^:/?]+)(?::(\d+))?/([^?]+)') {
        Write-Result 'HATA' 'PostgreSQL: DB_URL bicimi gecersiz (jdbc:postgresql://host:port/veritabani)'
        return
    }
    $dbHost = $Matches[1]                                   # $host PowerShell'in ayrilmis degiskeni; bu yuzden dbHost
    $dbPort = if ($Matches[2]) { $Matches[2] } else { '5432' }
    $dbName = $Matches[3]
    $dbUser = $envValues['DB_USERNAME']

    $psql = (Get-Command psql -ErrorAction SilentlyContinue).Source
    if (-not $psql) {
        $defaultPath = 'C:\Program Files\PostgreSQL\18\bin\psql.exe'
        if (Test-Path -LiteralPath $defaultPath) { $psql = $defaultPath }
        else {
            Write-Result 'HATA' 'PostgreSQL: psql bulunamadi (PATH veya varsayilan kurulum yolu)'
            return
        }
    }

    $env:PGPASSWORD = $envValues['DB_PASSWORD']   # yalnizca bu surecin ortaminda; ekrana yazilmaz
    try {
        # -w: sifre sormaz; -At: yalnizca deger, baslik/cerceve yok
        $output = & $psql -h $dbHost -p $dbPort -U $dbUser -d $dbName -w -At -c 'SHOW server_version_num' 2>&1
        $exitCode = $LASTEXITCODE
    } finally {
        Remove-Item Env:PGPASSWORD -ErrorAction SilentlyContinue   # is bitince sifreyi ortamdan sil
    }

    $versionLine = @($output | ForEach-Object { "$_" } | Where-Object { $_ -match '^\d{5,6}$' }) | Select-Object -First 1
    if ($exitCode -ne 0 -or -not $versionLine) {
        $firstLine = @($output | ForEach-Object { "$_" } | Where-Object { $_.Trim() }) | Select-Object -First 1
        Write-Result 'HATA' "PostgreSQL: baglanilamadi ($dbHost`:$dbPort/$dbName, kullanici $dbUser) - $firstLine"
        return
    }
    $major = [int]([int]$versionLine / 10000)   # 180006 -> 18
    if ($major -eq 18) { Write-Result 'OK' "PostgreSQL 18 ($dbHost`:$dbPort/$dbName, kullanici $dbUser)" }
    else { Write-Result 'HATA' "PostgreSQL: surum $major bulundu, 18 bekleniyor" }
}

# --- 6) Node 24: yalnizca arayuz gelistirirken gerekli (Maven kendi Node'unu indirir) -> UYARI ---
function Test-Node {
    if (-not (Get-Command node -ErrorAction SilentlyContinue)) {
        Write-Result 'UYARI' 'Node: bulunamadi (yalnizca npm run dev icin gerekli)'
        return
    }
    $version = (& node --version 2>$null)
    if ($version -match '^v24\.') { Write-Result 'OK' "Node $version" }
    else { Write-Result 'UYARI' "Node: $version bulundu, 24 bekleniyor (yalnizca npm run dev icin)" }
}

# --- Ana akis: proje kokunde calis, sonra cagiranin klasorune geri don ---
Push-Location (Split-Path -Parent $PSScriptRoot)   # betik scripts\ altinda; proje koku bir ust klasor
try {
    Write-Host 'Emlak Ofisi - ortam kontrolu' -ForegroundColor Cyan
    Test-Jdk
    Test-Docker
    $envValues = Test-EnvFile
    Test-GitIgnore
    Test-PostgreSql $envValues
    Test-Node
} finally {
    Pop-Location
}

if ($script:failureCount -eq 0) {
    Write-Host 'Ortam hazir.' -ForegroundColor Green
    exit 0
}
Write-Host "$($script:failureCount) kontrol basarisiz." -ForegroundColor Red
exit 1