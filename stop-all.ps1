# =====================================================================
# stop-all.ps1 - Arrete tous les microservices du projet Energie
#
# Principe :
#   - Repere les processus Java en ecoute sur les ports des microservices
#     (8888, 8761, 8080 a 8085) et les arrete.
#   - Ferme aussi la fenetre PowerShell dediee ouverte par start-all.ps1
#     lorsqu'elle est identifiee comme processus parent.
#   - Effectue un second passage pour arreter d'eventuels processus Java
#     du projet encore presents (service en cours de demarrage, orphelin).
#
# Les conteneurs Docker (MySQL, RabbitMQ, MailHog) ne sont pas arretes :
# pour cela, utiliser "docker compose down" depuis la racine du depot.
#
# Usage :
#   .\stop-all.ps1
# =====================================================================
[CmdletBinding()]
param(
    # Ports des microservices (config, discovery, services metier, gateway, simulateur)
    [int[]]$Ports = @(8888, 8761, 8080, 8081, 8082, 8083, 8084, 8085, 8086)
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

# Racine du depot = dossier qui contient ce script ($PSScriptRoot) : sert a
# reconnaitre les processus du projet sans dependre du nom du dossier clone.
$base = $PSScriptRoot
$baseJoker = [System.Management.Automation.WildcardPattern]::Escape($base)

$arretes = 0

# ---------------------------------------------------------------------
# 1. Arret des processus en ecoute sur les ports des microservices
# ---------------------------------------------------------------------
Write-Host ''
Write-Host '=== Arret des microservices ===' -ForegroundColor Cyan

foreach ($port in $Ports) {
    $connexions = Get-NetTCPConnection -LocalPort $port -State Listen -ErrorAction SilentlyContinue
    if (-not $connexions) {
        Write-Host "  Port $port : aucun processus en ecoute." -ForegroundColor DarkGray
        continue
    }

    $pids = @($connexions | Select-Object -ExpandProperty OwningProcess -Unique)
    foreach ($procId in $pids) {
        # PID 0 et 4 = processus systeme : a ne jamais arreter
        if ($procId -le 4) {
            continue
        }

        $processus = Get-Process -Id $procId -ErrorAction SilentlyContinue
        if (-not $processus) {
            continue
        }

        # Recherche la fenetre PowerShell parente eventuelle (lancee par start-all.ps1)
        $parentId = $null
        $infosProcessus = Get-CimInstance Win32_Process -Filter "ProcessId = $procId" -ErrorAction SilentlyContinue
        if ($infosProcessus -and $infosProcessus.ParentProcessId) {
            $parent = Get-CimInstance Win32_Process -Filter "ProcessId = $($infosProcessus.ParentProcessId)" -ErrorAction SilentlyContinue
            if ($parent -and
                $parent.Name -match '^(powershell|pwsh)\.exe$' -and
                $parent.CommandLine -like '*-NoExit*' -and
                $parent.CommandLine -like "*$baseJoker*") {
                $parentId = [int]$parent.ProcessId
            }
        }

        try {
            Stop-Process -Id $procId -Force -ErrorAction Stop
            Write-Host "  Port $port : $($processus.ProcessName) (PID $procId) arrete." -ForegroundColor Green
            $arretes++
        }
        catch {
            Write-Host "  Port $port : impossible d'arreter PID $procId ($($_.Exception.Message))." -ForegroundColor Yellow
        }

        # Ferme la fenetre PowerShell dediee au service, si elle a ete identifiee
        if ($parentId) {
            Stop-Process -Id $parentId -Force -ErrorAction SilentlyContinue
        }
    }
}

# ---------------------------------------------------------------------
# 2. Second passage : processus Java orphelins du projet (jar SNAPSHOT)
# ---------------------------------------------------------------------
$processusOrphelins = Get-CimInstance Win32_Process -Filter "Name = 'java.exe'" -ErrorAction SilentlyContinue |
    Where-Object {
        $_.CommandLine -like "*$baseJoker*" -and
        $_.CommandLine -like '*-1.0.0-SNAPSHOT.jar*'
    }

foreach ($orphelin in @($processusOrphelins)) {
    try {
        Stop-Process -Id $orphelin.ProcessId -Force -ErrorAction Stop
        Write-Host "  Processus Java du projet (PID $($orphelin.ProcessId)) arrete." -ForegroundColor Green
        $arretes++

        # Ferme aussi la fenetre PowerShell parente si elle a ete ouverte par start-all.ps1
        if ($orphelin.ParentProcessId) {
            $parent = Get-CimInstance Win32_Process -Filter "ProcessId = $($orphelin.ParentProcessId)" -ErrorAction SilentlyContinue
            if ($parent -and
                $parent.Name -match '^(powershell|pwsh)\.exe$' -and
                $parent.CommandLine -like '*-NoExit*' -and
                $parent.CommandLine -like "*$baseJoker*") {
                Stop-Process -Id $parent.ProcessId -Force -ErrorAction SilentlyContinue
            }
        }
    }
    catch {
        # Processus deja termine entre la detection et l'arret : rien a faire
    }
}

# ---------------------------------------------------------------------
# Recapitulatif
# ---------------------------------------------------------------------
Write-Host ''
if ($arretes -eq 0) {
    Write-Host 'Aucun microservice du projet n''etait demarre.' -ForegroundColor Yellow
}
else {
    Write-Host "$arretes processus arrete(s)." -ForegroundColor Green
}
Write-Host 'Les conteneurs Docker (MySQL, RabbitMQ, MailHog) restent demarres.' -ForegroundColor Yellow
Write-Host 'Pour les arreter : docker compose down (depuis la racine du depot)' -ForegroundColor Yellow
