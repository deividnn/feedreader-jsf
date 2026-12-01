<#
.SYNOPSIS
    Script idempotente de preparação e validação do ambiente Windows para o projeto feedreader-jsf.
.DESCRIPTION
    Verifica e instala (quando necessário) o Eclipse Temurin JDK 25, Apache Maven e Kiri (runkiri.com),
    além de configurar a variável JAVA_HOME e validar as versões instaladas.
.PARAMETER SkipInstall
    Quando informado, apenas valida o ambiente sem tentar instalar pré-requisitos ausentes.
#>
[CmdletBinding()]
param(
    # Flag que pula etapas de instalação e executa somente a validação do ambiente
    [switch]$SkipInstall
)

# Interrompe a execução em caso de erro de cmdlets PowerShell
$ErrorActionPreference = "Stop"

<#
.SYNOPSIS
    Executa um comando nativo isolando saída em stderr para compatibilidade com PowerShell 5.1.
#>
function Invoke-NativeSafe {
    param(
        # Bloco de script contendo a invocação do binário nativo
        [Parameter(Mandatory = $true)]
        [scriptblock]$Command
    )
    # Salva a preferência anterior de tratamento de erros
    $previous = $ErrorActionPreference
    try {
        # Evita falha falsa quando ferramentas nativas (como java -version) escrevem em stderr
        $ErrorActionPreference = "Continue"
        $output = & $Command 2>&1
        return [PSCustomObject]@{
            ExitCode = $LASTEXITCODE
            Output   = ($output | Out-String).Trim()
        }
    } finally {
        # Restaura a política original de erro
        $ErrorActionPreference = $previous
    }
}

<#
.SYNOPSIS
    Verifica se o JDK 25 está instalado e retorna o caminho da instalação quando encontrado.
#>
function Get-Jdk25Home {
    # Verifica primeiro a variável JAVA_HOME já configurada
    if ($env:JAVA_HOME -and (Test-Path (Join-Path $env:JAVA_HOME "bin\java.exe"))) {
        $res = Invoke-NativeSafe { & (Join-Path $env:JAVA_HOME "bin\java.exe") -version }
        if ($res.Output -match 'version "25\.') {
            return $env:JAVA_HOME
        }
    }
    # Procura instalações padrão do Eclipse Adoptium Temurin 25
    $candidatos = Get-ChildItem "C:\Program Files\Eclipse Adoptium" -Directory -ErrorAction SilentlyContinue |
                  Where-Object { $_.Name -like "jdk-25*" } |
                  Sort-Object Name -Descending
    if ($candidatos) {
        return $candidatos[0].FullName
    }
    return $null
}

<#
.SYNOPSIS
    Instala o Eclipse Temurin JDK 25 via winget e configura JAVA_HOME no escopo do usuário.
#>
function Install-Jdk25 {
    Write-Host "[1/3] Verificando Eclipse Temurin JDK 25..." -ForegroundColor Cyan
    $jdkHome = Get-Jdk25Home
    if (-not $jdkHome) {
        if ($SkipInstall) {
            throw "JDK 25 não encontrado (modo -SkipInstall ativo)."
        }
        Write-Host "Instalando EclipseAdoptium.Temurin.25.JDK via winget..." -ForegroundColor Yellow
        winget install --id EclipseAdoptium.Temurin.25.JDK --exact --accept-source-agreements --accept-package-agreements
        $jdkHome = Get-Jdk25Home
    }
    if (-not $jdkHome) {
        throw "Não foi possível localizar o diretório do JDK 25 após a instalação."
    }
    # Atualiza JAVA_HOME e PATH na sessão atual e no perfil de usuário do Windows
    $env:JAVA_HOME = $jdkHome
    if ($env:Path -notlike "*$jdkHome\bin*") {
        $env:Path = "$jdkHome\bin;$env:Path"
    }
    [Environment]::SetEnvironmentVariable("JAVA_HOME", $jdkHome, "User")
    $ver = Invoke-NativeSafe { java -version }
    Write-Host "JDK 25 pronto em $jdkHome`n$($ver.Output)" -ForegroundColor Green
}

<#
.SYNOPSIS
    Verifica a disponibilidade do Apache Maven e instala via winget caso esteja ausente.
#>
function Install-Maven {
    Write-Host "[2/3] Verificando Apache Maven..." -ForegroundColor Cyan
    $mvnCmd = Get-Command mvn -ErrorAction SilentlyContinue
    if (-not $mvnCmd) {
        if ($SkipInstall) {
            throw "Apache Maven (mvn) não encontrado no PATH (modo -SkipInstall ativo)."
        }
        Write-Host "Instalando Apache.Maven via winget..." -ForegroundColor Yellow
        winget install --id Apache.Maven --exact --accept-source-agreements --accept-package-agreements
    }
    $ver = Invoke-NativeSafe { mvn -version }
    if ($ver.ExitCode -ne 0) {
        throw "Falha ao validar Apache Maven: $($ver.Output)"
    }
    Write-Host "Maven pronto:`n$($ver.Output)" -ForegroundColor Green
}

<#
.SYNOPSIS
    Verifica a disponibilidade do Kiri (runkiri.com) e instala o pacote .msi oficial caso ausente.
#>
function Install-Kiri {
    Write-Host "[3/3] Verificando Kiri (https://runkiri.com/)..." -ForegroundColor Cyan
    $dockerCmd = Get-Command docker -ErrorAction SilentlyContinue
    $kiriInstalado = $false
    if ($dockerCmd) {
        $ctx = Invoke-NativeSafe { docker context ls }
        if ($ctx.ExitCode -eq 0 -and $ctx.Output -match '\bkiri\b') {
            $kiriInstalado = $true
        }
    }

    if (-not $kiriInstalado) {
        if ($SkipInstall) {
            throw "Kiri não encontrado nos contextos Docker (modo -SkipInstall ativo)."
        }
        # Detecta a arquitetura do sistema operacional Windows (x86_64 ou arm64)
        $arch = if ($env:PROCESSOR_ARCHITECTURE -eq "ARM64") { "windows-arm64" } else { "windows-x86_64" }
        Write-Host "Consultando manifesto oficial do Kiri para arquitetura $arch..." -ForegroundColor Yellow
        $manifesto = (Invoke-WebRequest -Uri "https://runkiri.com/downloads.js" -UseBasicParsing).Content

        # Extrai a URL do instalador .msi correspondente à arquitetura detectada
        $regex = "https://[^\s""']*${arch}[^\s""']*\.msi"
        $match = [regex]::Match($manifesto, $regex)
        if (-not $match.Success) {
            throw "Não foi possível localizar o link .msi do Kiri para $arch em https://runkiri.com/downloads.js"
        }

        # Baixa o instalador .msi para a pasta temporária e executa instalação passiva
        $msiUrl = $match.Value
        $msiPath = Join-Path $env:TEMP "kiri-installer.msi"
        Write-Host "Baixando Kiri de $msiUrl..." -ForegroundColor Yellow
        Invoke-WebRequest -Uri $msiUrl -OutFile $msiPath -UseBasicParsing
        Write-Host "Executando msiexec para instalar o Kiri..." -ForegroundColor Yellow
        Start-Process -FilePath "msiexec.exe" -ArgumentList "/i `"$msiPath`" /passive /norestart" -Wait
        Remove-Item -Path $msiPath -Force -ErrorAction SilentlyContinue
    }

    $ctxFinal = Invoke-NativeSafe { docker context ls }
    Write-Host "Kiri validado:`n$($ctxFinal.Output)" -ForegroundColor Green
}

# Execução sequencial das etapas de preparação e verificação do ambiente
Install-Jdk25
Install-Maven
Install-Kiri
Write-Host "`nAmbiente Windows pronto para compilar, testar e executar o feedreader-jsf com Kiri." -ForegroundColor Green
