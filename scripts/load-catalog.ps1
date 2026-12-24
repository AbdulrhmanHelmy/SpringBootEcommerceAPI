param(
    [string]$BaseUrl = 'http://127.0.0.1:8080/api',
    [ValidateRange(1,16)][int]$Concurrency = 4,
    [ValidateRange(1,250)][int]$RequestsPerWorker = 25
)
$ErrorActionPreference = 'Stop'
if (([uri]$BaseUrl).Host -notin @('127.0.0.1','localhost')) { throw 'Use a disposable loopback backend' }
$url = "$BaseUrl/v1/product?page=0&size=15"
$warmup = Invoke-WebRequest -Uri $url -TimeoutSec 10
if ($warmup.StatusCode -ne 200) { throw 'Catalog warmup failed' }
$timer = [Diagnostics.Stopwatch]::StartNew()
$results = 1..$Concurrency | ForEach-Object -Parallel {
    $client = [System.Net.Http.HttpClient]::new()
    $client.Timeout = [TimeSpan]::FromSeconds(10)
    try {
        for ($index=0; $index -lt $using:RequestsPerWorker; $index++) {
            $watch = [Diagnostics.Stopwatch]::StartNew()
            try {
                $response = $client.GetAsync($using:url).GetAwaiter().GetResult()
                try {
                    $null = $response.Content.ReadAsStringAsync().GetAwaiter().GetResult()
                    [PSCustomObject]@{status=[int]$response.StatusCode; milliseconds=$watch.Elapsed.TotalMilliseconds}
                } finally { $response.Dispose() }
            } catch {
                [PSCustomObject]@{status=0; milliseconds=$watch.Elapsed.TotalMilliseconds}
            }
        }
    } finally { $client.Dispose() }
} -ThrottleLimit $Concurrency
$timer.Stop()
$latencies = @($results.milliseconds | Sort-Object)
$count = $latencies.Count
$failed = @($results | Where-Object { $_.status -ne 200 }).Count
if ($count -ne $Concurrency*$RequestsPerWorker) { throw 'Incomplete request run' }
[PSCustomObject]@{
    requests=$count
    concurrency=$Concurrency
    failures=$failed
    elapsedSeconds=[Math]::Round($timer.Elapsed.TotalSeconds,3)
    requestsPerSecond=[Math]::Round($count/$timer.Elapsed.TotalSeconds,2)
    medianMilliseconds=[Math]::Round($latencies[[Math]::Ceiling($count*0.50)-1],2)
    p95Milliseconds=[Math]::Round($latencies[[Math]::Ceiling($count*0.95)-1],2)
    maximumMilliseconds=[Math]::Round($latencies[-1],2)
} | ConvertTo-Json
if ($failed -gt 0) { throw 'Catalog load test returned failed requests' }
