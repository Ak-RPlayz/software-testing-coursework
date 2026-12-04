
$ErrorActionPreference = "Stop"

$baseUrl = "http://localhost:8080"

$evidence = "evidence/LO3/batch-08-performance"

New-Item -ItemType Directory -Force `
    -Path $evidence | Out-Null

$allResults = @()
$summary = @()
$duplicateResults = @()

# Shared worker used by concurrent requests
$worker = {

    param($Url, $ManifestNo, $CarrierId, $Gate)

    $ErrorActionPreference = "Stop"

    $manifest = @{
        manifestNo = $ManifestNo
        carrier = @{
            carrierId = $CarrierId
            name = "Performance Test Carrier"
            contactEmail = "test@example.com"
        }
        dispatchDate = "2026-11-20"
        originWarehouse = "EDI-01"
        parcels = @(
            @{
                tariffCode = "TRF-1"
                weightKg = 2.5
            },
            @{
                tariffCode = "TRF-2"
                weightKg = 0.8
            }
        )
    }

    $json = $manifest | ConvertTo-Json -Depth 10

    # Wait until all workers are ready
    $Gate.SignalAndWait() | Out-Null

    $timer = [System.Diagnostics.Stopwatch]::StartNew()

    $status = 0
    $shipmentRef = ""
    $errorMessage = ""

    try {

        $response = Invoke-WebRequest `
            -Uri "$Url/dispatch/manifests" `
            -Method POST `
            -ContentType "application/json" `
            -Body $json `
            -UseBasicParsing `
            -TimeoutSec 30

        $status = [int]$response.StatusCode

        if ($status -eq 201) {
            $shipmentRef = (
                $response.Content | ConvertFrom-Json
            ).shipmentRef
        }

    }
    catch {

        if ($null -ne $_.Exception.Response) {
            $status = [int]$_.Exception.Response.StatusCode
        }

        $errorMessage = $_.Exception.Message
    }
    finally {
        $timer.Stop()
    }

    [PSCustomObject]@{
        ManifestNo = $ManifestNo
        CarrierId = $CarrierId
        ShipmentRef = $shipmentRef
        Status = $status
        LatencyMs = [Math]::Round(
            $timer.Elapsed.TotalMilliseconds, 3
        )
        Error = $errorMessage
    }
}

function Invoke-ConcurrentBatch {

    param(
        [int]$Count,
        [bool]$Duplicate = $false
    )

    $carrierId = [guid]::NewGuid().ToString()
    $sharedManifest = [guid]::NewGuid().ToString()

    $pool = [RunspaceFactory]::CreateRunspacePool(
        1, $Count
    )

    $pool.Open()

    $gate = [System.Threading.Barrier]::new($Count + 1)

    $tasks = @()
    $results = @()

    try {

        for ($i = 0; $i -lt $Count; $i++) {

            if ($Duplicate) {
                $manifestNo = $sharedManifest
            }
            else {
                $manifestNo = [guid]::NewGuid().ToString()
            }

            $ps = [PowerShell]::Create()

            $ps.RunspacePool = $pool

            $null = $ps.AddScript($worker.ToString())
            $null = $ps.AddArgument($baseUrl)
            $null = $ps.AddArgument($manifestNo)
            $null = $ps.AddArgument($carrierId)
            $null = $ps.AddArgument($gate)

            $tasks += @{
                PowerShell = $ps
                Handle = $ps.BeginInvoke()
            }
        }

        # Release workers together
        $gate.SignalAndWait() | Out-Null

        $batchTimer = `
            [System.Diagnostics.Stopwatch]::StartNew()

        foreach ($task in $tasks) {

            $results += @(
                $task.PowerShell.EndInvoke($task.Handle)
            )
        }

        $batchTimer.Stop()

        return @{
            Results = $results
            DurationSeconds = $batchTimer.Elapsed.TotalSeconds
        }

    }
    finally {

        foreach ($task in $tasks) {
            $task.PowerShell.Dispose()
        }

        $gate.Dispose()
        $pool.Close()
        $pool.Dispose()
    }
}

function Get-Percentile {

    param(
        [double[]]$Values,
        [double]$Percentile
    )

    if ($Values.Count -eq 0) {
        return $null
    }

    $sorted = @($Values | Sort-Object)

    $index = [Math]::Max(
        0,
        [Math]::Ceiling(
            $Percentile * $sorted.Count
        ) - 1
    )

    return $sorted[$index]
}

function Remove-TestShipments {

    param($Results)

    foreach ($result in $Results) {

        if ($result.Status -eq 201 -and
            $result.ShipmentRef) {

            try {

                Invoke-WebRequest `
                    -Uri "$baseUrl/shipments/$($result.ShipmentRef)" `
                    -Method DELETE `
                    -UseBasicParsing `
                    -TimeoutSec 30 | Out-Null

            }
            catch {
                Write-Warning "Cleanup failed: $($result.ShipmentRef)"
            }
        }
    }
}

# Verify health

$health = Invoke-RestMethod `
    -Uri "$baseUrl/actuator/health"

if ($health.status -ne "UP") {
    throw "Application is not healthy"
}

# Warm-up requests

Write-Host "=== WARM-UP ==="

for ($i = 0; $i -lt 5; $i++) {

    $warmup = Invoke-ConcurrentBatch -Count 1

    if ($warmup.Results[0].Status -ne 201) {
        throw "Warm-up registration failed"
    }

    Remove-TestShipments $warmup.Results
}

# Performance and scalability experiments

Write-Host ""
Write-Host "=== PERFORMANCE EXPERIMENTS ==="

foreach ($concurrency in @(1, 5, 10)) {

    for ($repeat = 1; $repeat -le 3; $repeat++) {

        $runResults = @()
        $elapsedSeconds = 0

        for ($i = 0; $i -lt 30; $i += $concurrency) {

            $batch = Invoke-ConcurrentBatch `
                -Count $concurrency

            $runResults += $batch.Results
            $elapsedSeconds += $batch.DurationSeconds
        }

        foreach ($result in $runResults) {

            $result | Add-Member `
                -NotePropertyName Concurrency `
                -NotePropertyValue $concurrency

            $result | Add-Member `
                -NotePropertyName Repetition `
                -NotePropertyValue $repeat
        }

        $allResults += $runResults

        $successful = @(
            $runResults |
                Where-Object { $_.Status -eq 201 }
        )

        $latencies = @(
            $successful |
                ForEach-Object { $_.LatencyMs }
        )

        $mean = $null
        $median = $null
        $p95 = $null
        $stdDev = $null

        if ($latencies.Count -gt 0) {

            $mean = (
                $latencies | Measure-Object -Average
            ).Average

            $median = Get-Percentile $latencies 0.50
            $p95 = Get-Percentile $latencies 0.95

            if ($latencies.Count -gt 1) {

                $sumSquared = 0

                foreach ($value in $latencies) {
                    $sumSquared += [Math]::Pow(
                        $value - $mean, 2
                    )
                }

                $stdDev = [Math]::Sqrt(
                    $sumSquared /
                    ($latencies.Count - 1)
                )
            }
        }

        $record = [PSCustomObject]@{
            Concurrency = $concurrency
            Repetition = $repeat
            Requests = $runResults.Count
            Successful = $successful.Count
            Failed = $runResults.Count - $successful.Count
            SuccessRate = [Math]::Round(
                100 * $successful.Count /
                $runResults.Count, 2
            )
            MeanMs = $mean
            MedianMs = $median
            P95Ms = $p95
            StdDevMs = $stdDev
            ThroughputRPS = [Math]::Round(
                $successful.Count / $elapsedSeconds, 3
            )
        }

        $summary += $record

        Write-Host (
            "Concurrency={0} Run={1} Success={2}/{3} Mean={4:N2}ms P95={5:N2}ms Throughput={6:N2}req/s" -f `
            $concurrency,
            $repeat,
            $successful.Count,
            $runResults.Count,
            $mean,
            $p95,
            $record.ThroughputRPS
        )

        Remove-TestShipments $runResults
    }
}

# Concurrent duplicate registration

Write-Host ""
Write-Host "=== CONCURRENT DUPLICATE EXPERIMENTS ==="

for ($repeat = 1; $repeat -le 5; $repeat++) {

    $batch = Invoke-ConcurrentBatch `
        -Count 10 `
        -Duplicate $true

    $created = @(
        $batch.Results |
            Where-Object { $_.Status -eq 201 }
    ).Count

    $conflicts = @(
        $batch.Results |
            Where-Object { $_.Status -eq 409 }
    ).Count

    $unexpected = 10 - $created - $conflicts

    $passed = (
        $created -eq 1 -and
        $conflicts -eq 9 -and
        $unexpected -eq 0
    )

    $duplicateResults += [PSCustomObject]@{
        Repetition = $repeat
        Requests = 10
        Created = $created
        Conflicts = $conflicts
        Unexpected = $unexpected
        Passed = $passed
    }

    $batch.Results |
        Export-Csv `
            "$evidence/duplicate-run-$repeat.csv" `
            -NoTypeInformation

    Write-Host (
        "Run={0} Created={1} Conflicts={2} Unexpected={3} Passed={4}" -f `
        $repeat,
        $created,
        $conflicts,
        $unexpected,
        $passed
    )

    Remove-TestShipments $batch.Results
}

# Save results

$allResults |
    Export-Csv "$evidence/raw-latencies.csv" `
        -NoTypeInformation

$summary |
    Export-Csv "$evidence/performance-summary.csv" `
        -NoTypeInformation

$duplicateResults |
    Export-Csv "$evidence/concurrency-summary.csv" `
        -NoTypeInformation

Write-Host ""
Write-Host "=== PERFORMANCE SUMMARY ==="

$summary | Format-Table -AutoSize

Write-Host ""
Write-Host "=== CONCURRENCY SUMMARY ==="

$duplicateResults | Format-Table -AutoSize

Write-Host ""
Write-Host "Results saved to $evidence"
