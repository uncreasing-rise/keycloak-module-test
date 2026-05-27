param(
    [string]$ProjectDir = "C:\Users\hoang\Workspace\keycloak-module-test",
    [string]$ContainerName = "keycloak_dev_test"
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path $ProjectDir)) {
    throw "Project directory not found: $ProjectDir"
}

Write-Host "Building provider module (skip tests) in $ProjectDir ..."
mvn -f "$ProjectDir\pom.xml" clean package -DskipTests

Write-Host "Restarting Keycloak container: $ContainerName ..."
docker restart $ContainerName | Out-Null

Write-Host "Done. Module jar rebuilt and Keycloak restarted."