param(
    [string]$ThemeRepo = "C:\Users\hoang\Workspace\hues-theme-demo",
    [string]$ContainerName = "keycloak_dev_test"
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $ThemeRepo)) {
    throw "Theme repo not found: $ThemeRepo"
}

Write-Host "Stopping Keycloak container (if running): $ContainerName ..."
$running = docker ps --filter "name=^/$ContainerName$" --format "{{.Names}}"
if ($running -eq $ContainerName) {
    docker stop $ContainerName | Out-Null
}

Write-Host "Building Keycloakify theme in $ThemeRepo ..."
npm run build-keycloak-theme --prefix "$ThemeRepo"

Write-Host "Starting Keycloak container: $ContainerName ..."
docker start $ContainerName | Out-Null

Write-Host "Done. Refresh login page to see updated UI."