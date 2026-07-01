$ErrorActionPreference = 'Stop'

$rootCategoryUrl = 'https://www.greating.co.kr/market/marketList?ctgryId=50'
$hostBase = 'https://www.greating.co.kr'
$userAgent = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0 Safari/537.36'
$productsCsvPath = Join-Path $PSScriptRoot 'products_for_description.csv'
$updateSqlPath = Join-Path $PSScriptRoot 'update_product_descriptions.sql'
$missingCsvPath = Join-Path $PSScriptRoot 'product_description_missing.csv'
$sections = @('message', 'detailInfo', 'package', 'nutri')
$sep = [char]31

function Get-UrlContent([string]$url, [hashtable]$headers) {
    $client = New-Object System.Net.WebClient
    foreach ($key in $headers.Keys) {
        $client.Headers.Add($key, [string]$headers[$key])
    }
    $bytes = $client.DownloadData($url)
    return [System.Text.Encoding]::UTF8.GetString($bytes)
}

function Read-CleanCsv($path) {
    $lines = Get-Content -Path $path -Encoding Default | Where-Object { -not [string]::IsNullOrWhiteSpace($_) }
    return $lines | ConvertFrom-Csv
}

function Normalize-Text([string]$value) {
    if ($null -eq $value) { return '' }
    return (($value -replace '<[^>]+>', '') -replace '\s+', ' ').Trim()
}

function Decode-Html([string]$value) {
    return [System.Net.WebUtility]::HtmlDecode($value)
}

function Get-QueryString([hashtable]$data) {
    $parts = New-Object System.Collections.Generic.List[string]
    foreach ($key in $data.Keys) {
        $parts.Add(([Uri]::EscapeDataString($key) + '=' + [Uri]::EscapeDataString([string]$data[$key])))
    }
    return [string]::Join('&', $parts)
}

function Get-CategoryMap {
    $html = Get-UrlContent $rootCategoryUrl @{ 'User-Agent' = $userAgent }
    $regex = [regex]::new('<a\b[^>]*href=["''](?<href>[^"'']*/market/marketList\?ctgryId=(?<id>\d+)[^"'']*)["''][^>]*>(?<text>.*?)</a>', 'IgnoreCase,Singleline')
    $map = @{}

    foreach ($match in $regex.Matches($html)) {
        $name = Decode-Html (Normalize-Text $match.Groups['text'].Value)
        $href = Decode-Html $match.Groups['href'].Value
        if ([string]::IsNullOrWhiteSpace($name)) { continue }
        if ($href.StartsWith('/')) { $href = $hostBase + $href }
        if (-not $map.ContainsKey($name)) {
            $map[$name] = [pscustomobject]@{
                Name = $name
                Id = $match.Groups['id'].Value
                Url = $href
            }
        }
    }

    return $map
}

function Get-GoodsRows($category) {
    $rows = New-Object System.Collections.Generic.List[object]
    $page = 1
    $pageSize = 20
    while ($true) {
        $startPage = (($page - 1) * $pageSize) + 1
        $endPage = $startPage + $pageSize - 1
        $query = Get-QueryString @{
            page = $page
            sPage = $startPage
            ePage = $endPage
            ctgryId = $category.Id
            IL_CTGRY_ID = $category.Id
            SORT_TYPE = 'dvMd'
            SORT_TYPE_P = 'dvMd'
            IL_ITEM_FILTER_ID = ''
            IL_ITEM_FILTER_ID2 = ''
            AL_FILTER_ID = ''
            IL_ITEM_FILTER_ID4 = ''
            SAFETY_SCORE_VAL = ''
            SOLD_OUT_CHECK = 'false'
            UseCache = 'Y'
            isPersonal = 'N'
        }
        $url = "$hostBase/biz/market/getGoodsList?$query"
        $json = Get-UrlContent $url @{
            'User-Agent' = $userAgent
            'Accept' = 'application/json, text/javascript, */*; q=0.01'
            'X-Requested-With' = 'XMLHttpRequest'
            'Referer' = $category.Url
        }
        $response = $json | ConvertFrom-Json

        if ($null -eq $response.rows -or $response.rows.Count -eq 0) { break }
        foreach ($row in $response.rows) { $rows.Add($row) }
        if ($response.rows.Count -lt $pageSize) { break }
        $page++
    }
    return $rows
}

function Get-ProductUrl($category, $row) {
    $itemId = [string]$row.IL_ITEM_ID
    $itemCategoryId = [string]$row.IL_CTGRY_ID
    if ([string]::IsNullOrWhiteSpace($itemCategoryId)) { $itemCategoryId = $category.Id }
    return "$hostBase/market/marketDetail?ctgryId=$itemCategoryId&itemId=$itemId"
}

function Get-SectionOuterHtml([string]$html, [string]$targetClass) {
    $startRegex = [regex]::new('<section\b[^>]*>', 'IgnoreCase')
    $classRegex = [regex]::new('class\s*=\s*["''](?<class>[^"'']+)["'']', 'IgnoreCase')
    $tokenRegex = [regex]::new('</?section\b[^>]*>', 'IgnoreCase')

    foreach ($start in $startRegex.Matches($html)) {
        $classMatch = $classRegex.Match($start.Value)
        if (-not $classMatch.Success) { continue }
        $classes = $classMatch.Groups['class'].Value -split '\s+'
        if (-not ($classes -contains $targetClass) -or -not ($classes -contains 'tab-content__sect')) { continue }

        $depth = 0
        foreach ($token in $tokenRegex.Matches($html, $start.Index)) {
            if ($token.Value.StartsWith('</')) {
                $depth--
            } else {
                $depth++
            }
            if ($depth -eq 0) {
                return $html.Substring($start.Index, $token.Index + $token.Length - $start.Index)
            }
        }
    }
    return $null
}

function Get-DetailDescription([string]$url) {
    $html = Get-UrlContent $url @{ 'User-Agent' = $userAgent }
    $found = New-Object System.Collections.Generic.List[string]
    $missing = New-Object System.Collections.Generic.List[string]
    foreach ($section in $sections) {
        $outer = Get-SectionOuterHtml $html $section
        if ([string]::IsNullOrWhiteSpace($outer)) {
            $missing.Add($section)
        } else {
            $found.Add($outer.Trim())
        }
    }
    $descriptionHtml = [string]::Join("`n", $found)
    $descriptionHtml = Convert-RelativeImageSources $descriptionHtml

    return [pscustomobject]@{
        Html = $descriptionHtml
        MissingSections = [string]::Join(',', $missing)
    }
}

function Convert-RelativeImageSources([string]$html) {
    if ([string]::IsNullOrWhiteSpace($html)) {
        return $html
    }

    return [regex]::Replace(
        $html,
        '(<img\b[^>]*\bsrc\s*=\s*["''])(/[^"'']*)(["''])',
        { param($m) $m.Groups[1].Value + $hostBase + $m.Groups[2].Value + $m.Groups[3].Value },
        [System.Text.RegularExpressions.RegexOptions]::IgnoreCase)
}

function Get-SqlLiteral([string]$chunk) {
    foreach ($delimiter in @('~', '!', '#', '^', '$', '%')) {
        if (-not $chunk.Contains($delimiter)) {
            return "q'$delimiter$chunk$delimiter'"
        }
    }
    return "'" + ($chunk -replace "'", "''") + "'"
}

function Add-ClobUpdateSql($sqlLines, [int]$id, [string]$html) {
    $sqlLines.Add('DECLARE')
    $sqlLines.Add('  v_desc CLOB;')
    $sqlLines.Add('  v_chunk VARCHAR2(32767);')
    $sqlLines.Add('BEGIN')
    $sqlLines.Add('  DBMS_LOB.CREATETEMPORARY(v_desc, TRUE);')

    $chunkSize = 2500
    for ($offset = 0; $offset -lt $html.Length; $offset += $chunkSize) {
        $length = [Math]::Min($chunkSize, $html.Length - $offset)
        $chunk = $html.Substring($offset, $length)
        $literal = Get-SqlLiteral $chunk
        $sqlLines.Add("  v_chunk := $literal;")
        $sqlLines.Add('  DBMS_LOB.WRITEAPPEND(v_desc, LENGTH(v_chunk), v_chunk);')
    }

    $sqlLines.Add("  UPDATE products SET description = v_desc, updated_at = SYSTIMESTAMP WHERE id = $id;")
    $sqlLines.Add('  DBMS_LOB.FREETEMPORARY(v_desc);')
    $sqlLines.Add('END;')
    $sqlLines.Add('/')
}

$products = Read-CleanCsv $productsCsvPath
$categoryMap = Get-CategoryMap
$neededCategoryNames = $products | Select-Object -ExpandProperty CATEGORY_NAME -Unique

$detailUrlByProductKey = @{}
foreach ($categoryName in $neededCategoryNames) {
    if (-not $categoryMap.ContainsKey($categoryName)) {
        throw "Cannot find category on source site: $categoryName"
    }
    $category = $categoryMap[$categoryName]
    $rows = Get-GoodsRows $category
    foreach ($row in $rows) {
        $productName = ([string]$row.ITEM_NAME).Trim()
        if ([string]::IsNullOrWhiteSpace($productName)) { continue }
        $key = "$categoryName$sep$productName"
        if (-not $detailUrlByProductKey.ContainsKey($key)) {
            $detailUrlByProductKey[$key] = Get-ProductUrl $category $row
        }
    }
    Write-Host "Mapped category '$categoryName': $($rows.Count) source products"
}

$unmappedProducts = $products | Where-Object {
    $key = "$($_.CATEGORY_NAME)$sep$($_.PRODUCT_NAME)"
    -not $detailUrlByProductKey.ContainsKey($key)
}

if ($unmappedProducts.Count -gt 0) {
    $wantedNames = @{}
    foreach ($product in $unmappedProducts) {
        $wantedNames[[string]$product.PRODUCT_NAME] = $true
    }

    $alreadyCrawledCategoryNames = @{}
    foreach ($name in $neededCategoryNames) {
        $alreadyCrawledCategoryNames[$name] = $true
    }

    foreach ($category in $categoryMap.Values) {
        if ($alreadyCrawledCategoryNames.ContainsKey($category.Name)) { continue }
        $rows = Get-GoodsRows $category
        $matchedInCategory = 0
        foreach ($row in $rows) {
            $productName = ([string]$row.ITEM_NAME).Trim()
            if (-not $wantedNames.ContainsKey($productName)) { continue }

            foreach ($product in ($unmappedProducts | Where-Object { $_.PRODUCT_NAME -eq $productName })) {
                $key = "$($product.CATEGORY_NAME)$sep$productName"
                if (-not $detailUrlByProductKey.ContainsKey($key)) {
                    $detailUrlByProductKey[$key] = Get-ProductUrl $category $row
                    $matchedInCategory++
                }
            }
        }

        if ($matchedInCategory -gt 0) {
            Write-Host "Fallback matched in '$($category.Name)': $matchedInCategory"
        }
    }
}

$sqlLines = New-Object System.Collections.Generic.List[string]
$sqlLines.Add('set define off')
$sqlLines.Add('whenever sqlerror exit sql.sqlcode rollback')

$missingRows = New-Object System.Collections.Generic.List[object]
$successCount = 0
$index = 0

foreach ($product in $products) {
    $index++
    $id = [int]$product.ID
    $categoryName = [string]$product.CATEGORY_NAME
    $productName = [string]$product.PRODUCT_NAME
    $key = "$categoryName$sep$productName"

    if (-not $detailUrlByProductKey.ContainsKey($key)) {
        $missingRows.Add([pscustomobject]@{ ID = $id; Category = $categoryName; Product = $productName; Url = ''; Reason = 'detail url not mapped' })
        continue
    }

    $url = $detailUrlByProductKey[$key]
    try {
        $detail = Get-DetailDescription $url
        if ([string]::IsNullOrWhiteSpace($detail.Html)) {
            $missingRows.Add([pscustomobject]@{ ID = $id; Category = $categoryName; Product = $productName; Url = $url; Reason = 'no target sections found' })
            continue
        }
        if (-not [string]::IsNullOrWhiteSpace($detail.MissingSections)) {
            $missingRows.Add([pscustomobject]@{ ID = $id; Category = $categoryName; Product = $productName; Url = $url; Reason = "missing sections: $($detail.MissingSections)" })
        }
        Add-ClobUpdateSql $sqlLines $id $detail.Html
        $successCount++
    }
    catch {
        $missingRows.Add([pscustomobject]@{ ID = $id; Category = $categoryName; Product = $productName; Url = $url; Reason = $_.Exception.Message })
    }

    if (($index % 25) -eq 0 -or $index -eq $products.Count) {
        Write-Host "Prepared $index / $($products.Count)"
    }
}

$sqlLines.Add('commit;')
$sqlLines.Add('exit')
$utf8NoBom = New-Object System.Text.UTF8Encoding($false)
[System.IO.File]::WriteAllLines($updateSqlPath, $sqlLines, $utf8NoBom)

if ($missingRows.Count -gt 0) {
    $missingRows | Export-Csv -NoTypeInformation -Encoding UTF8 $missingCsvPath
} elseif (Test-Path -LiteralPath $missingCsvPath) {
    Remove-Item -LiteralPath $missingCsvPath
}

Write-Host "Products in DB CSV: $($products.Count)"
Write-Host "Prepared updates: $successCount"
Write-Host "Missing/warnings: $($missingRows.Count)"
Write-Host "SQL path: $updateSqlPath"
if ($missingRows.Count -gt 0) {
    Write-Host "Missing CSV: $missingCsvPath"
}
