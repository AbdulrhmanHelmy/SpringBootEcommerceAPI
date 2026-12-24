param(
    [string]$BaseUrl = 'http://127.0.0.1:8080/api',
    [string]$Output = (Join-Path (Split-Path -Parent $PSScriptRoot) 'docs/api/openapi.json')
)
$ErrorActionPreference = 'Stop'
if (([uri]$BaseUrl).Host -notin @('127.0.0.1','localhost')) { throw 'Use the verified local backend' }
$response = Invoke-WebRequest -Uri "$BaseUrl/v3/api-docs" -TimeoutSec 20
$spec = $response.Content | ConvertFrom-Json -AsHashtable
if (!$spec.openapi -or !$spec.paths['/v1/orders/checkout'] -or !$spec.paths['/v1/auth/refresh'] -or !$spec.paths['/v1/admin/reports/commerce']) {
    throw 'Incomplete OpenAPI contract'
}
$spec.servers = @(@{url='/api'})
$spec | ConvertTo-Json -Depth 100 | Set-Content -LiteralPath $Output -Encoding utf8
Write-Output "Exported $($spec.paths.Count) paths to $Output"
