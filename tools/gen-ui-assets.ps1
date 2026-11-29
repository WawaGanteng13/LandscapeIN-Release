#requires -Version 5.1
<#
.SYNOPSIS
  Generator sekali-pakai bank aset UI (BUKAN bagian APK).
  Kunci dibaca dari local.properties saat jalan; TIDAK PERNAH dicetak/dilog.
  Tiap eksekusi = 1 render. Kuota dicatat di tools/ui-assets-kuota.log.
.EXAMPLE
  powershell -File tools/gen-ui-assets.ps1 -Nama empty-chat -Prompt "..."
#>
param(
    [Parameter(Mandatory = $true)][string]$Nama,
    [Parameter(Mandatory = $true)][string]$Prompt
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$prop = Join-Path $root 'local.properties'
$baris = Get-Content $prop | Where-Object { $_ -match '^GEMINI_API_KEY=' } | Select-Object -First 1
if (-not $baris) { throw 'GEMINI_API_KEY tidak ada di local.properties' }
$kunci = $baris.Substring('GEMINI_API_KEY='.Length).Trim()
if ([string]::IsNullOrWhiteSpace($kunci)) { throw 'GEMINI_API_KEY kosong' }

$model = 'gemini-2.5-flash-image'
$url = "https://generativelanguage.googleapis.com/v1beta/models/$($model):generateContent"
$badan = @{
    contents = @(@{ parts = @(@{ text = $Prompt }) })
    generationConfig = @{ responseModalities = @('TEXT', 'IMAGE') }
} | ConvertTo-Json -Depth 6

$resp = Invoke-RestMethod -Uri $url -Method Post -Headers @{
    'x-goog-api-key' = $kunci
    'Content-Type' = 'application/json'
} -Body $badan

$kunci = $null
$badan = $null

$data = $null
foreach ($c in $resp.candidates) {
    foreach ($p in $c.content.parts) {
        if ($p.inlineData -and $p.inlineData.data) { $data = $p.inlineData.data; break }
    }
    if ($data) { break }
}
if (-not $data) { throw 'Model tidak mengembalikan gambar' }

$dirOut = Join-Path $root 'app/src/main/assets/ui'
New-Item -ItemType Directory -Force -Path $dirOut | Out-Null
$mentah = Join-Path $dirOut ($Nama + '.raw')
[IO.File]::WriteAllBytes($mentah, [Convert]::FromBase64String($data))

# Konversi ke JPEG80 maks 1024px via System.Drawing; gagal = simpan mentah.
$final = Join-Path $dirOut ($Nama + '.jpg')
try {
    Add-Type -AssemblyName System.Drawing
    $img = [Drawing.Image]::FromFile($mentah)
    $skala = [Math]::Min(1.0, 1024.0 / [Math]::Max($img.Width, $img.Height))
    $w = [int]($img.Width * $skala); $h = [int]($img.Height * $skala)
    $bmp = New-Object Drawing.Bitmap($w, $h)
    try {
        $g = [Drawing.Graphics]::FromImage($bmp)
        try {
            $g.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
            $g.DrawImage($img, 0, 0, $w, $h)
        } finally { $g.Dispose() }
    } finally { $img.Dispose() }
    try {
        $codec = [Drawing.Imaging.ImageCodecInfo]::GetImageEncoders() |
            Where-Object { $_.MimeType -eq 'image/jpeg' } | Select-Object -First 1
        $par = New-Object Drawing.Imaging.EncoderParameters(1)
        $par.Param[0] = New-Object Drawing.Imaging.EncoderParameter(
            [Drawing.Imaging.Encoder]::Quality, [long]80)
        $bmp.Save($final, $codec, $par)
        $par.Param[0].Dispose(); $par.Dispose()
    } finally { $bmp.Dispose() }
    Remove-Item $mentah -Force
    "OK $Nama ${w}x${h} jpg"
} catch {
    Move-Item -Force $mentah (Join-Path $dirOut ($Nama + '.png'))
    "OK $Nama native-png (konversi gagal: $($_.Exception.Message))"
}

$log = Join-Path $PSScriptRoot 'ui-assets-kuota.log'
Add-Content -Path $log -Value "$((Get-Date).ToString('yyyy-MM-dd HH:mm:ss')) $Nama $model 1-render"
