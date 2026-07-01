$ErrorActionPreference = 'Stop'

$csvPath = Join-Path $PSScriptRoot 'product_picture_urls.csv'
$destDir = 'C:\hieating-files\uploads\products'
$updateSqlPath = Join-Path $PSScriptRoot 'update_product_picture_uris.sql'
$failedCsvPath = Join-Path $PSScriptRoot 'product_picture_download_failures.csv'

New-Item -ItemType Directory -Force -Path $destDir | Out-Null

$csvLines = Get-Content -Path $csvPath | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
$rows = $csvLines | ConvertFrom-Csv | Where-Object {
    $_.ID -match '^\d+$' -and $_.PICTURE_SAVED_LOCATION -match '^https?://'
}

$updates = New-Object System.Collections.Generic.List[string]
$failures = New-Object System.Collections.Generic.List[object]
$client = New-Object System.Net.WebClient
$client.Headers.Add('User-Agent', 'Mozilla/5.0')

$total = $rows.Count
$index = 0

foreach ($row in $rows) {
    $index++
    $id = [int]$row.ID
    $url = [string]$row.PICTURE_SAVED_LOCATION

    try {
        $uri = [Uri]$url
        $leaf = [System.IO.Path]::GetFileName($uri.AbsolutePath)
        if ([string]::IsNullOrWhiteSpace($leaf)) {
            $leaf = "product-picture-$id.jpg"
        }

        $leaf = [Uri]::UnescapeDataString($leaf)
        $safeLeaf = ($leaf -replace '[\\/:*?"<>|]', '_')
        $fileName = "${id}_$safeLeaf"
        $targetPath = Join-Path $destDir $fileName
        $dbUri = "/uploads/products/$fileName"

        if (-not (Test-Path -LiteralPath $targetPath)) {
            $client.DownloadFile($url, $targetPath)
        }

        $fileInfo = Get-Item -LiteralPath $targetPath
        if ($fileInfo.Length -le 0) {
            throw "Downloaded file is empty"
        }

        $updates.Add("update product_pictures set picture_saved_location = '$dbUri', updated_at = systimestamp where id = $id;")
    }
    catch {
        $failures.Add([pscustomobject]@{
            ID = $id
            URL = $url
            Error = $_.Exception.Message
        })
    }

    if (($index % 50) -eq 0 -or $index -eq $total) {
        Write-Host "Processed $index / $total"
    }
}

if ($failures.Count -gt 0) {
    $failures | Export-Csv -NoTypeInformation -Encoding UTF8 $failedCsvPath
}
elseif (Test-Path -LiteralPath $failedCsvPath) {
    Remove-Item -LiteralPath $failedCsvPath
}

$sql = New-Object System.Collections.Generic.List[string]
$sql.Add('set define off')
$sql.Add('whenever sqlerror exit sql.sqlcode rollback')
foreach ($line in $updates) {
    $sql.Add($line)
}
$sql.Add('commit;')
$sql.Add('exit')
$sql | Set-Content -Path $updateSqlPath -Encoding ASCII

Write-Host "Successful downloads: $($updates.Count)"
Write-Host "Failed downloads: $($failures.Count)"
Write-Host "Update SQL: $updateSqlPath"
if ($failures.Count -gt 0) {
    Write-Host "Failure CSV: $failedCsvPath"
}
