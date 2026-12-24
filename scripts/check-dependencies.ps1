$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$wrapper = if ($IsWindows -or $env:OS -eq 'Windows_NT') { Join-Path $root 'mvnw.cmd' } else { Join-Path $root 'mvnw' }
$tree = Join-Path ([IO.Path]::GetTempPath()) ("ecommerce-dependencies-" + [Guid]::NewGuid() + ".txt")
Push-Location $root
try {
    & $wrapper -B dependency:tree "-DoutputFile=$tree"
    if ($LASTEXITCODE -ne 0) { throw 'Maven dependency resolution failed' }
    $queries = @(Get-Content -LiteralPath $tree | ForEach-Object {
        if ($_ -match '([\w.-]+):([\w.-]+):jar:([\w.-]+):(compile|runtime|test|provided)') {
            [PSCustomObject]@{ package = @{ ecosystem = 'Maven'; name = "$($Matches[1]):$($Matches[2])" }; version = $Matches[3] }
        }
    } | Sort-Object { $_.package.name }, version -Unique)
    if ($queries.Count -eq 0) { throw 'No resolved dependencies found' }
    [xml]$pom = Get-Content -Raw -LiteralPath (Join-Path $root 'pom.xml')
    $jacocoVersion = $pom.project.properties.'jacoco.version'
    $queries += @('jacoco-maven-plugin','org.jacoco.agent','org.jacoco.core','org.jacoco.report') | ForEach-Object {
        [PSCustomObject]@{ package = @{ ecosystem = 'Maven'; name = "org.jacoco:$_" }; version = $jacocoVersion }
    }
    $response = Invoke-RestMethod -Uri 'https://api.osv.dev/v1/querybatch' -Method Post -ContentType 'application/json' `
        -Body (@{ queries = $queries } | ConvertTo-Json -Depth 8 -Compress) -TimeoutSec 60
    if ($response.results.Count -ne $queries.Count) { throw 'Incomplete OSV result set' }
    $affected = 0
    for ($index = 0; $index -lt $queries.Count; $index++) {
        if ($response.results[$index].vulns) {
            $affected++
            Write-Output "$($queries[$index].package.name):$($queries[$index].version) - $($response.results[$index].vulns.id -join ', ')"
        }
    }
    Write-Output "Scanned $($queries.Count) Maven coordinates; affected: $affected"
    if ($affected -gt 0) { throw 'Dependency advisories detected' }
} finally {
    Pop-Location
    if (Test-Path -LiteralPath $tree) { Remove-Item -LiteralPath $tree }
}
