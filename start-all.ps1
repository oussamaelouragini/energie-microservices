# =====================================================================
# start-all.ps1 - Demarre tous les microservices du projet Energie
#
# Deroulement :
#   1. Verifie que le moteur Docker tourne et que les conteneurs
#      d'infrastructure (MySQL, RabbitMQ, MailHog) sont demarres.
#   2. Verifie que les jars sont construits et que les ports sont libres.
#   3. Lance config-server dans sa propre fenetre PowerShell et attend
#      sa reponse HTTP sur le port 8888.
#   4. Lance discovery-server dans sa propre fenetre PowerShell et attend
#      sa reponse HTTP sur le port 8761.
#   5. Lance ensuite les services metier et la Gateway, chacun dans
#      sa propre fenetre PowerShell.
#
# Usage :
#   .\start-all.ps1
#   .\start-all.ps1 -TimeoutSecondes 120
#
# Prerequis : jars construits avec .\mvnw.cmd -DskipTests package
#             depuis la racine du depot.
# =====================================================================
[CmdletBinding()]
param(
    # Duree maximale d'attente (en secondes) pour config-server et discovery-server
    [int]$TimeoutSecondes = 90
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'

# Racine du depot = dossier qui contient ce script ($PSScriptRoot), quel que
# soit le nom du dossier obtenu apres un git clone ou le dossier courant.
$base = $PSScriptRoot

# Liste ordonnee des services a demarrer.
# Les deux premiers ont un role technique (configuration puis annuaire Eureka) :
# les autres ne sont lances qu'apres leur disponibilite confirmee.
$services = @(
    [pscustomobject]@{ Nom = 'config-server';        Port = 8888; Jar = 'config-server\target\config-server-1.0.0-SNAPSHOT.jar' },
    [pscustomobject]@{ Nom = 'discovery-server';     Port = 8761; Jar = 'discovery-server\target\discovery-server-1.0.0-SNAPSHOT.jar' },
    [pscustomobject]@{ Nom = 'security-service';     Port = 8085; Jar = 'security-service\target\security-service-1.0.0-SNAPSHOT.jar' },
    [pscustomobject]@{ Nom = 'meter-service';        Port = 8081; Jar = 'meter-service\target\meter-service-1.0.0-SNAPSHOT.jar' },
    [pscustomobject]@{ Nom = 'reading-service';      Port = 8082; Jar = 'reading-service\target\reading-service-1.0.0-SNAPSHOT.jar' },
    [pscustomobject]@{ Nom = 'billing-service';      Port = 8083; Jar = 'billing-service\target\billing-service-1.0.0-SNAPSHOT.jar' },
    [pscustomobject]@{ Nom = 'notification-service'; Port = 8084; Jar = 'notification-service\target\notification-service-1.0.0-SNAPSHOT.jar' },
    [pscustomobject]@{ Nom = 'meter-simulator';      Port = 8086; Jar = 'meter-simulator\target\meter-simulator-1.0.0-SNAPSHOT.jar' },
    [pscustomobject]@{ Nom = 'api-gateway';          Port = 8080; Jar = 'api-gateway\target\api-gateway-1.0.0-SNAPSHOT.jar' }
)

# Conteneurs Docker indispensables au fonctionnement des microservices
$conteneurs = @('energie-mysql', 'energie-rabbitmq', 'energie-mailhog')

# ---------------------------------------------------------------------
# Fonctions utilitaires
# ---------------------------------------------------------------------

# Verifie que le moteur Docker repond (daemon lance et accessible).
function Test-DockerActif {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        return $false
    }
    $anciennePreference = $ErrorActionPreference
    $ErrorActionPreference = 'SilentlyContinue'
    try {
        & docker info --format '{{.ServerVersion}}' *> $null
        return ($LASTEXITCODE -eq 0)
    }
    catch {
        return $false
    }
    finally {
        $ErrorActionPreference = $anciennePreference
    }
}

# Verifie qu'un conteneur Docker existe et qu'il est en cours d'execution.
function Test-ConteneurActif {
    param([string]$Nom)
    $anciennePreference = $ErrorActionPreference
    $ErrorActionPreference = 'SilentlyContinue'
    try {
        $etat = & docker inspect -f '{{.State.Running}}' $Nom 2>$null
        return ($LASTEXITCODE -eq 0 -and "$etat".Trim() -eq 'true')
    }
    catch {
        return $false
    }
    finally {
        $ErrorActionPreference = $anciennePreference
    }
}

# Indique si un port TCP est deja en ecoute (service deja demarre).
function Test-PortOccupe {
    param([int]$Port)
    $connexions = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    return ($null -ne $connexions -and @($connexions).Count -gt 0)
}

# Lance un service dans une nouvelle fenetre PowerShell.
# La fenetre reste ouverte (-NoExit) pour pouvoir consulter les logs.
function Start-FenetreService {
    param([pscustomobject]$Service)

    $cheminJar = Join-Path $base $Service.Jar
    $titre = "energie - $($Service.Nom) (port $($Service.Port))"
    # La commande est interpretee par la nouvelle fenetre PowerShell :
    # titre de la fenetre, banniere, puis lancement du jar.
    $commande = "`$Host.UI.RawUI.WindowTitle = '$titre'; " +
                "Write-Host '=== $($Service.Nom) (port $($Service.Port)) ===' -ForegroundColor Cyan; " +
                "java -jar '$cheminJar'"

    Start-Process -FilePath 'powershell.exe' `
        -WorkingDirectory $base `
        -ArgumentList @('-NoExit', '-NoProfile', '-Command', $commande) | Out-Null

    Write-Host "  -> $($Service.Nom) lance dans une nouvelle fenetre (port $($Service.Port))." -ForegroundColor Green
}

# Attend que l'endpoint de sante d'un service reponde HTTP 200.
# Retourne $true si le service est pret avant le delai, $false sinon.
function Wait-ServicePret {
    param(
        [string]$Nom,
        [int]$Port,
        [string]$Chemin,
        [int]$DelaiSecondes
    )

    $url = "http://localhost:$Port$Chemin"
    Write-Host "Attente de $Nom sur $url (max $DelaiSecondes s)..." -ForegroundColor Yellow
    $limite = (Get-Date).AddSeconds($DelaiSecondes)

    while ((Get-Date) -lt $limite) {
        try {
            $reponse = Invoke-WebRequest -Uri $url -UseBasicParsing -TimeoutSec 2
            if ($reponse.StatusCode -eq 200) {
                Write-Host "  -> $Nom repond (HTTP 200)." -ForegroundColor Green
                return $true
            }
        }
        catch {
            # Service encore en cours de demarrage : on reessaie
        }
        Start-Sleep -Milliseconds 500
    }

    Write-Host "  -> ERREUR : $Nom ne repond pas sur le port $Port apres $DelaiSecondes s." -ForegroundColor Red
    return $false
}

# ---------------------------------------------------------------------
# 1. Verification de Docker et de l'infrastructure
# ---------------------------------------------------------------------
Write-Host ''
Write-Host '=== 1. Verification de Docker ===' -ForegroundColor Cyan

if (-not (Test-DockerActif)) {
    Write-Host 'ERREUR : Docker ne repond pas. Demarrez Docker Desktop puis relancez ce script.' -ForegroundColor Red
    exit 1
}
Write-Host '  -> Moteur Docker actif.' -ForegroundColor Green

$conteneursArretes = @()
foreach ($nomConteneur in $conteneurs) {
    if (Test-ConteneurActif -Nom $nomConteneur) {
        Write-Host "  -> Conteneur $nomConteneur actif." -ForegroundColor Green
    }
    else {
        $conteneursArretes += $nomConteneur
    }
}

if ($conteneursArretes.Count -gt 0) {
    Write-Host "ERREUR : conteneur(s) non demarre(s) : $($conteneursArretes -join ', ')." -ForegroundColor Red
    Write-Host 'Lancez l''infrastructure depuis la racine du depot puis relancez ce script :' -ForegroundColor Yellow
    Write-Host '  docker compose up -d' -ForegroundColor Yellow
    exit 1
}

# ---------------------------------------------------------------------
# 2. Verification des jars et des ports
# ---------------------------------------------------------------------
Write-Host ''
Write-Host '=== 2. Verification des jars et des ports ===' -ForegroundColor Cyan

$jarsManquants = @()
foreach ($service in $services) {
    $cheminJar = Join-Path $base $service.Jar
    if (-not (Test-Path $cheminJar)) {
        $jarsManquants += $service.Jar
    }
}
if ($jarsManquants.Count -gt 0) {
    Write-Host 'ERREUR : jars introuvables :' -ForegroundColor Red
    $jarsManquants | ForEach-Object { Write-Host "  - $_" -ForegroundColor Red }
    Write-Host 'Construisez le projet depuis la racine du depot :' -ForegroundColor Yellow
    Write-Host '  .\mvnw.cmd -DskipTests package' -ForegroundColor Yellow
    exit 1
}
Write-Host '  -> Tous les jars sont presents.' -ForegroundColor Green

$portsOccupes = @()
foreach ($service in $services) {
    if (Test-PortOccupe -Port $service.Port) {
        $portsOccupes += "$($service.Nom) ($($service.Port))"
    }
}
if ($portsOccupes.Count -gt 0) {
    Write-Host "ERREUR : port(s) deja utilise(s) : $($portsOccupes -join ', ')." -ForegroundColor Red
    Write-Host 'Arretez les services existants avec .\stop-all.ps1 puis relancez ce script.' -ForegroundColor Yellow
    exit 1
}
Write-Host '  -> Tous les ports sont libres.' -ForegroundColor Green

# ---------------------------------------------------------------------
# 3. config-server (8888) puis attente de sa disponibilite
# ---------------------------------------------------------------------
Write-Host ''
Write-Host '=== 3. Demarrage de config-server ===' -ForegroundColor Cyan

$configServer = $services | Where-Object { $_.Nom -eq 'config-server' }
$discoveryServer = $services | Where-Object { $_.Nom -eq 'discovery-server' }
$autresServices = $services | Where-Object { $_.Nom -notin @('config-server', 'discovery-server') }

Start-FenetreService -Service $configServer

# Les autres services lisent leur configuration via config-server : on attend
# qu'il reponde sur 8888 avant de continuer.
$configPret = Wait-ServicePret -Nom 'config-server' -Port 8888 -Chemin '/actuator/health' -DelaiSecondes $TimeoutSecondes
if (-not $configPret) {
    Write-Host 'Arret du script : config-server doit etre operationnel avant de lancer les autres services.' -ForegroundColor Red
    Write-Host 'Consultez la fenetre config-server, corrigez le probleme puis relancez .\start-all.ps1.' -ForegroundColor Yellow
    exit 1
}

# ---------------------------------------------------------------------
# 4. discovery-server (8761) puis attente de sa disponibilite
# ---------------------------------------------------------------------
Write-Host ''
Write-Host '=== 4. Demarrage de discovery-server ===' -ForegroundColor Cyan

Start-FenetreService -Service $discoveryServer

# Les services metier et la Gateway s'enregistrent aupres d'Eureka : on attend
# que discovery-server reponde sur 8761 avant de les lancer.
$discoveryPret = Wait-ServicePret -Nom 'discovery-server' -Port 8761 -Chemin '/actuator/health' -DelaiSecondes $TimeoutSecondes
if (-not $discoveryPret) {
    Write-Host 'Arret du script : discovery-server doit etre operationnel avant de lancer les services metier.' -ForegroundColor Red
    Write-Host 'Consultez la fenetre discovery-server, corrigez le probleme puis relancez .\start-all.ps1.' -ForegroundColor Yellow
    exit 1
}

# ---------------------------------------------------------------------
# 5. Services metier et Gateway (chacun dans sa propre fenetre)
# ---------------------------------------------------------------------
Write-Host ''
Write-Host '=== 5. Demarrage des services metier et de la Gateway ===' -ForegroundColor Cyan

foreach ($service in $autresServices) {
    Start-FenetreService -Service $service
    # Court delai pour eviter de lancer toutes les fenetres exactement en meme temps
    Start-Sleep -Milliseconds 300
}

# ---------------------------------------------------------------------
# Recapitulatif
# ---------------------------------------------------------------------
Write-Host ''
Write-Host '=== Microservices lances ===' -ForegroundColor Cyan
Write-Host '  Gateway        : http://localhost:8080'
Write-Host '  Eureka         : http://localhost:8761'
Write-Host '  Config Server  : http://localhost:8888'
Write-Host '  Swagger        : http://localhost:8081/swagger-ui.html a 8086 (sauf 8080 Gateway)'
Write-Host '  RabbitMQ       : http://localhost:15672 (guest / guest)'
Write-Host '  MailHog        : http://localhost:8025'
Write-Host ''
Write-Host 'Les services s''enregistrent dans Eureka et chargent leur configuration : patientez quelques secondes.' -ForegroundColor Yellow
Write-Host 'Pour tout arreter : .\stop-all.ps1 (les conteneurs Docker restent demarres).' -ForegroundColor Yellow
