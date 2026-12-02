
# ==========================================
# EduControl - Arranque automatico Backend
# ==========================================

$ErrorActionPreference = "Stop"

# Ir a la carpeta backend
Set-Location $PSScriptRoot

Write-Host ""
Write-Host "======================================" -ForegroundColor Cyan
Write-Host "       EDUCONTROL - BACKEND" -ForegroundColor Cyan
Write-Host "======================================" -ForegroundColor Cyan

# Configuracion MySQL - XAMPP
$env:DB_URL = "jdbc:mysql://localhost:3306/gestion_academica"
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = ""

# Configuracion del servidor
$env:SERVER_PORT = "8080"
$env:DB_DDL_AUTO = "update"

# Crear una clave JWT permanente si no existe
$archivoClave = Join-Path $PSScriptRoot ".jwt-secret"

if (-not (Test-Path $archivoClave)) {

    Write-Host "Generando clave JWT por primera vez..." -ForegroundColor Yellow

    $bytes = New-Object byte[] 32
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $rng.GetBytes($bytes)

    $clave = [Convert]::ToBase64String($bytes)

    $rng.Dispose()

    Set-Content -Path $archivoClave -Value $clave -NoNewline

    Write-Host "Clave JWT guardada." -ForegroundColor Green
}

# Recuperar siempre la misma clave
$env:APP_JWT_SECRET = (Get-Content $archivoClave -Raw).Trim()

if ([string]::IsNullOrWhiteSpace($env:APP_JWT_SECRET)) {
    throw "No se pudo cargar la clave JWT."
}

Write-Host "MySQL: configurado" -ForegroundColor Green
Write-Host "JWT: configurado" -ForegroundColor Green
Write-Host "Iniciando Spring Boot..." -ForegroundColor Cyan
Write-Host ""

# Iniciar backend
.\mvnw.cmd spring-boot:run
