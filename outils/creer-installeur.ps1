<#
.SYNOPSIS
    Crée l'application Windows autonome ou son installeur (T10.5), avec jpackage.

.DESCRIPTION
    1. Maven compile le projet et range le jar + ses dépendances dans target\installeur.
    2. jpackage (fourni avec le JDK) ajoute un Java réduit à ce dont l'application a besoin :
       l'utilisateur n'a PAS besoin d'installer Java.

    Le même script sert en local et dans GitHub Actions (workflow release.yml).

.PARAMETER Type
    app-image : un dossier avec MaisonConnectee.exe, prêt à lancer (aucun outil en plus).
    msi / exe : un installeur Windows. Demande WiX Toolset 3 (déjà prévu dans la CI).

.PARAMETER Version
    Numéro de version de l'installeur, par exemple 1.0.0.

.EXAMPLE
    .\outils\creer-installeur.ps1 -Type app-image
    puis lancer target\dist\MaisonConnectee\MaisonConnectee.exe
#>
param(
    [ValidateSet('app-image', 'msi', 'exe')]
    [string]$Type = 'app-image',
    [string]$Version = '1.0.0'
)

$ErrorActionPreference = 'Stop'
$racine = Split-Path -Parent $PSScriptRoot
Set-Location $racine

# jpackage du JDK courant (JAVA_HOME en priorité, sinon celui du PATH).
$jpackage = if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\jpackage.exe' } else { 'jpackage' }

Write-Host "1/2  Préparation du jar et des dépendances (Maven)..."
& .\mvnw.cmd -B -ntp -q -Pinstalleur package -DskipTests '-Dcheckstyle.skip' '-Dspotbugs.skip' '-Djacoco.skip'
if ($LASTEXITCODE -ne 0) { throw "Maven a échoué" }

$dist = Join-Path $racine 'target\dist'
if (Test-Path $dist) { Remove-Item -Recurse -Force $dist }

# Modules Java embarqués : java.se (le Java standard) + ce dont ont besoin le HTTPS vers Claude
# (crypto, magasin de certificats Windows), les formats français (localedata) et les librairies.
$modules = 'java.se,jdk.unsupported,jdk.crypto.ec,jdk.crypto.mscapi,jdk.localedata,jdk.charsets,jdk.zipfs'

$options = @(
    '--type', $Type,
    '--name', 'MaisonConnectee',
    '--app-version', $Version,
    '--vendor', 'Projet POO - Maison connectee',
    '--description', 'Maison connectee simulee (JavaFX)',
    '--input', 'target\installeur',
    '--main-jar', 'maison-connectee.jar',
    '--main-class', 'ma.projet.maisonconnectee.Launcher',
    '--add-modules', $modules,
    '--java-options', '-Dfile.encoding=UTF-8 --enable-native-access=ALL-UNNAMED',
    '--dest', $dist
)
if ($Type -ne 'app-image') {
    $options += @(
        '--win-menu', '--win-menu-group', 'Maison Connectee',
        '--win-shortcut',
        '--win-dir-chooser',
        # Installation dans le profil de l'utilisateur : pas besoin d'être administrateur.
        '--win-per-user-install',
        # Identifiant fixe : une nouvelle version remplace l'ancienne au lieu de s'installer à côté.
        '--win-upgrade-uuid', '13e4aa11-291a-46d4-a9eb-1b5def55a213'
    )
}

Write-Host "2/2  jpackage ($Type, version $Version)..."
& $jpackage @options
if ($LASTEXITCODE -ne 0) { throw "jpackage a échoué" }

Write-Host "Terminé :"
Get-ChildItem $dist | ForEach-Object { Write-Host "  $($_.FullName)" }
