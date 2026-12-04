
$ErrorActionPreference = "Stop"

$baseUrl = "http://localhost:8080"
$bucket = "campusshop-dispatch-manifests"
$table = "campusshop-shipments"
$region = "eu-central-1"
$script:passed = 0
$script:failed = 0

$carrierId = [guid]::NewGuid().ToString()
$manifestNo = [guid]::NewGuid().ToString()

$tempDir = Join-Path ([System.IO.Path]::GetTempPath()) `
    ([guid]::NewGuid().ToString())

New-Item -ItemType Directory -Path $tempDir | Out-Null

function Assert-Test {
    param(
        [string]$Name,
        [bool]$Condition
    )

    if ($Condition) {
        $script:passed++
        Write-Host "[PASS] $Name" -ForegroundColor Green
    }
    else {
        $script:failed++
        Write-Host "[FAIL] $Name" -ForegroundColor Red
    }
}

function Send-Request {
    param(
        [string]$Method,
        [string]$Path,
        [string]$File = ""
    )

    $responseFile = Join-Path $tempDir "response.json"

    $arguments = @(
        "-sS", "-X", $Method,
        "-o", $responseFile,
        "-w", "%{http_code}",
        "$baseUrl$Path"
    )

    if ($File -ne "") {
        $arguments += @(
            "-H", "Content-Type: application/json",
            "--data-binary", "@$File"
        )
    }

    $status = & curl.exe @arguments

    if ($LASTEXITCODE -ne 0) {
        throw "HTTP request failed: $Method $Path"
    }

    return @{
        Status = [int]$status
        Body = [System.IO.File]::ReadAllText($responseFile)
        Hash = (Get-FileHash $responseFile -Algorithm SHA256).Hash
    }
}

function New-Manifest {
    param(
        [string]$ManifestId,
        [string]$Date,
        [string]$TariffCode,
        [string]$File
    )

    $manifest = @{
        manifestNo = $ManifestId
        carrier = @{
            carrierId = $carrierId
            name = "System Test Carrier"
            contactEmail = "testing@example.com"
        }
        dispatchDate = $Date
        originWarehouse = "EDI-01"
        parcels = @(
            @{
                tariffCode = $TariffCode
                weightKg = 2.5
            }
        )
        customField = "Preserve original manifest bytes"
    }

    $json = $manifest | ConvertTo-Json -Depth 10

    [System.IO.File]::WriteAllText(
        $File,
        $json,
        [System.Text.UTF8Encoding]::new($false)
    )
}

Write-Host "=== SHIPMENT SYSTEM TESTS ==="

# ST01: Health

$health = Send-Request "GET" "/actuator/health"

Assert-Test "ST01 - Application health" (
    $health.Status -eq 200 -and
    ($health.Body | ConvertFrom-Json).status -eq "UP"
)

# ST02: Registration

$manifestFile = Join-Path $tempDir "manifest.json"

New-Manifest $manifestNo "2026-11-20" `
    "TRF-1" $manifestFile

$registration = Send-Request "POST" `
    "/dispatch/manifests" $manifestFile

Assert-Test "ST02 - Valid manifest registration" (
    $registration.Status -eq 201
)

if ($registration.Status -ne 201) {
    throw $registration.Body
}

$shipment = $registration.Body | ConvertFrom-Json
$shipmentRef = $shipment.shipmentRef

$key = "manifests/$carrierId/$shipmentRef.json"

# ST03: Inspect DynamoDB

$dbKey = "shipmentRef={S=$shipmentRef}"

$dbResponse = docker compose exec -T localstack `
    awslocal dynamodb get-item `
    --region $region `
    --table-name $table `
    --key $dbKey `
    --consistent-read `
    --output json
if ($LASTEXITCODE -ne 0) {
    throw "DynamoDB inspection failed"
}

$dbItem = ($dbResponse | Out-String | ConvertFrom-Json).Item

Assert-Test "ST03 - Correct DynamoDB item" (
    $null -ne $dbItem -and
    $dbItem.shipmentRef.S -eq $shipmentRef -and
    $dbItem.manifestNo.S -eq $manifestNo -and
    $dbItem.carrierId.S -eq $carrierId -and
    $dbItem.manifestKey.S -eq $key -and
    $dbItem.state.S -eq "REGISTERED" -and
    [decimal]$dbItem.totalCharge.N -eq 8.25
)

# ST04: Inspect actual S3 object

docker compose exec -T localstack `
    awslocal s3 cp "s3://$bucket/$key" `
    "/tmp/$shipmentRef.json" | Out-Null

if ($LASTEXITCODE -ne 0) {
    throw "S3 download failed"
}

$hashOutput = docker compose exec -T localstack `
    sha256sum "/tmp/$shipmentRef.json"

$storedHash = ($hashOutput -split "\s+")[0]

$originalHash = (
    Get-FileHash $manifestFile -Algorithm SHA256
).Hash

Assert-Test "ST04 - S3 original bytes preserved" (
    $storedHash -eq $originalHash
)

# ST05: Retrieve summary

$summary = Send-Request "GET" `
    "/shipments/$shipmentRef"

Assert-Test "ST05 - Retrieve shipment" (
    $summary.Status -eq 200 -and
    ($summary.Body | ConvertFrom-Json).shipmentRef `
        -eq $shipmentRef
)

# ST06: Retrieve original manifest

$archived = Send-Request "GET" `
    "/shipments/$shipmentRef/manifest"

Assert-Test "ST06 - Verbatim manifest retrieval" (
    $archived.Status -eq 200 -and
    $archived.Hash -eq $originalHash
)

# ST07: Duplicate registration

$duplicate = Send-Request "POST" `
    "/dispatch/manifests" $manifestFile

Assert-Test "ST07 - Duplicate rejected" (
    $duplicate.Status -eq 409 -and
    ($duplicate.Body | ConvertFrom-Json).errorCode `
        -eq "DUPLICATE_MANIFEST"
)

# ST08: Dispatch date ordering

$secondFile = Join-Path $tempDir "second.json"

New-Manifest ([guid]::NewGuid().ToString()) `
    "2026-11-18" "TRF-1" $secondFile

$second = Send-Request "POST" `
    "/dispatch/manifests" $secondFile

if ($second.Status -ne 201) {
    throw $second.Body
}

$secondRef = (
    $second.Body | ConvertFrom-Json
).shipmentRef

$list = Send-Request "GET" `
    "/carriers/$carrierId/shipments"

$items = ConvertFrom-Json -InputObject $list.Body
Write-Host "=== ST08 DIAGNOSTICS ==="
Write-Host "HTTP status: $($list.Status)"
Write-Host "Expected first: $secondRef"
Write-Host "Expected second: $shipmentRef"
Write-Host "Item count: $($items.Count)"
Write-Host "Response: $($list.Body)"
Write-Host ""
Write-Host "=== ST08 DIAGNOSTICS ==="
Write-Host "HTTP status: $($list.Status)"
Write-Host "Expected first shipment: $secondRef"
Write-Host "Expected second shipment: $shipmentRef"
Write-Host "Actual item count: $($items.Count)"
Write-Host "Actual response:"
Write-Host $list.Body

foreach ($item in $items) {
    Write-Host "Ref: $($item.shipmentRef)"
    Write-Host "Date: $($item.dispatchDate)"
}

Assert-Test "ST08 - Ascending dispatch date" (
    $list.Status -eq 200 -and
    $items.Count -eq 2 -and
    $items[0].shipmentRef -eq $secondRef -and
    $items[1].shipmentRef -eq $shipmentRef
)

# ST09: Unknown tariff

$unknownFile = Join-Path $tempDir "unknown.json"

New-Manifest ([guid]::NewGuid().ToString()) `
    "2026-11-21" "TRF-999" $unknownFile

$unknown = Send-Request "POST" `
    "/dispatch/manifests" $unknownFile

$unknownShipment = $unknown.Body | ConvertFrom-Json

Assert-Test "ST09 - Unknown tariff retained" (
    $unknown.Status -eq 201 -and
    $unknownShipment.parcels[0].rating -eq "UNRATED" -and
    $unknownShipment.parcelCount -eq 1 -and
    [decimal]$unknownShipment.totalCharge -eq 0 -and
    $null -eq $unknownShipment.parcels[0].charge
)

# ST10: Delete shipment

$deleted = Send-Request "DELETE" `
    "/shipments/$shipmentRef"

Assert-Test "ST10 - Delete registered shipment" (
    $deleted.Status -eq 204
)

# ST11: Verify persistent storage deletion

$dbResponse = docker compose exec -T localstack `
    awslocal dynamodb get-item `
    --region $region `
    --table-name $table `
    --key $dbKey `
    --consistent-read `
    --output json

if ($LASTEXITCODE -ne 0) {
    throw "DynamoDB inspection failed"
}

$deletedItem = (
    $dbResponse | Out-String | ConvertFrom-Json
).Item

$s3Response = docker compose exec -T localstack `
    awslocal s3api list-objects-v2 `
    --bucket $bucket `
    --prefix $key `
    --output json

if ($LASTEXITCODE -ne 0) {
    throw "S3 inspection failed"
}

$s3Objects = $s3Response | Out-String | ConvertFrom-Json
Write-Host "=== ST11 DIAGNOSTICS ==="
Write-Host "DynamoDB response:"
Write-Host ($dbResponse | Out-String)
Write-Host "Item is null: $($null -eq $deletedItem)"
Write-Host "S3 response:"
Write-Host ($s3Response | Out-String)
Write-Host "S3 count: $($s3Objects.KeyCount)"
Write-Host ""
Write-Host "=== ST11 DIAGNOSTICS ==="

Write-Host "DynamoDB response:"
Write-Host ($dbResponse | Out-String)

Write-Host "DynamoDB item is null:"
Write-Host ($null -eq $deletedItem)

Write-Host "S3 response:"
Write-Host ($s3Response | Out-String)

Write-Host "S3 object count: $($s3Objects.KeyCount)"
Write-Host "Expected deleted key: $key"

$remainingObjects = @(
    $s3Objects.Contents |
        Where-Object { $null -ne $_ }
)

Assert-Test "ST11 - Both storage resources removed" (
    $null -eq $deletedItem -and
    $remainingObjects.Count -eq 0
)

# ST12: Retrieve deleted shipment

$missing = Send-Request "GET" `
    "/shipments/$shipmentRef"

Assert-Test "ST12 - Deleted shipment not found" (
    $missing.Status -eq 404 -and
    ($missing.Body | ConvertFrom-Json).errorCode `
        -eq "SHIPMENT_NOT_FOUND"
)

# ST13: Delete again

$deleteAgain = Send-Request "DELETE" `
    "/shipments/$shipmentRef"

Assert-Test "ST13 - Repeated deletion rejected" (
    $deleteAgain.Status -eq 404
)

# Clean up remaining test shipments

Send-Request "DELETE" "/shipments/$secondRef" | Out-Null

if ($unknown.Status -eq 201) {
    Send-Request "DELETE" `
        "/shipments/$($unknownShipment.shipmentRef)" |
        Out-Null
}

docker compose exec -T localstack `
    rm -f "/tmp/$shipmentRef.json"

Remove-Item $tempDir -Recurse -Force

Write-Host ""
Write-Host "=== SYSTEM TEST SUMMARY ==="
Write-Host "Passed: $script:passed"
Write-Host "Failed: $script:failed"
Write-Host "Total:  $($script:passed + $script:failed)"

if ($script:failed -gt 0) {
    exit 1
}

exit 0
