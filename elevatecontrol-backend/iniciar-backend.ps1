# ElevateControl v0.8: inicializacao no Windows sem gravar senhas em arquivos.
# Pre-requisitos: Java 21, MySQL rodando e Maven acessivel pelo terminal.
$ErrorActionPreference = 'Stop'

function Ler-Senha([string]$rotulo) {
    $segura = Read-Host -Prompt $rotulo -AsSecureString
    $ponteiro = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($segura)
    try {
        return [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ponteiro)
    } finally {
        [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ponteiro)
    }
}

try {
    $env:DB_URL = 'jdbc:mysql://localhost:3306/elevatecontrol?useUnicode=true&characterEncoding=utf8&serverTimezone=UTC'
    $env:DB_USER = 'root'
    $env:BOOTSTRAP_ADMIN_NAME = 'Administrador Inicial'
    $env:BOOTSTRAP_ADMIN_EMAIL = 'admin@exemplo.com'

    Write-Host 'ElevateControl v0.8 - Backend' -ForegroundColor Cyan
    Write-Host 'MySQL: localhost:3306/elevatecontrol | usuario: root'
    Write-Host 'Administrador inicial: admin@exemplo.com'
    Write-Host 'Digite as senhas abaixo. Os caracteres digitados nao serao exibidos.'

    $env:DB_PASSWORD = Ler-Senha 'Senha do MySQL para root'
    $env:BOOTSTRAP_ADMIN_PASSWORD = Ler-Senha 'Senha temporaria do administrador (min. 12 caracteres)'

    if ($env:BOOTSTRAP_ADMIN_PASSWORD.Length -lt 12) {
        throw 'A senha temporaria precisa ter 12 caracteres ou mais.'
    }

    $pasta = Split-Path -Parent $MyInvocation.MyCommand.Path
    Set-Location -LiteralPath $pasta
    $mvnWrapper = Join-Path $pasta 'mvnw.cmd'
    if (Test-Path -LiteralPath $mvnWrapper) {
        $comando = $mvnWrapper
    } else {
        $mvn = Get-Command 'mvn.cmd' -ErrorAction SilentlyContinue
        if (-not $mvn) { $mvn = Get-Command 'mvn' -ErrorAction SilentlyContinue }
        if (-not $mvn) {
            throw 'Maven nao encontrado no PATH. Instale Maven ou execute no Spring Tools configurando DB_PASSWORD e BOOTSTRAP_ADMIN_PASSWORD em Environment.'
        }
        $comando = $mvn.Source
    }
    Write-Host 'Iniciando o Spring Boot na porta 8090...' -ForegroundColor Green
    & $comando 'spring-boot:run'
    if ($LASTEXITCODE -ne 0) {
        throw "Maven finalizou com o codigo $LASTEXITCODE."
    }
} catch {
    Write-Host "Erro: $($_.Exception.Message)" -ForegroundColor Red
    exit 1
} finally {
    Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:BOOTSTRAP_ADMIN_PASSWORD -ErrorAction SilentlyContinue
}
