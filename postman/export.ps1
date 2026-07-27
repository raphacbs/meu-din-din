$ErrorActionPreference = "Stop"

$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$outputPath = Join-Path $scriptDir "openapi.json"
$url = "http://localhost:8080/v3/api-docs"

try {
    $response = Invoke-WebRequest -Uri $url -UseBasicParsing
    $response.Content | Set-Content -Path $outputPath -Encoding UTF8
    Write-Host "OpenAPI spec exportado com sucesso: $outputPath"
} catch {
    Write-Error "Nao foi possivel acessar o app em $url. Verifique se a API esta rodando com o profile 'dev' (spring.profiles.active=dev)."
    exit 1
}
