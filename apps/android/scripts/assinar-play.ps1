# Assina o AAB já compilado. A chave de upload é local, distinta da chave do Google Play.
[CmdletBinding()]
param([switch]$CriarChave)
$ErrorActionPreference = 'Stop'
if ($env:OS -ne 'Windows_NT') { throw 'Este script usa a proteção de dados do Windows.' }
$pasta = Join-Path $env:LOCALAPPDATA 'BibliaTraduzida\Play'
$chave = Join-Path $pasta 'upload.p12'
$segredo = Join-Path $pasta 'upload.dpapi'
$entrada = Join-Path $PSScriptRoot '..\app\build\outputs\bundle\release\app-release.aab'
$destino = Join-Path $PSScriptRoot '..\build\google-play'
$saida = Join-Path $destino 'bibliatraduzida.aab'
if (!(Test-Path -LiteralPath $entrada)) { throw 'Compile :app:bundleRelease primeiro.' }
New-Item -ItemType Directory -Path $destino -Force | Out-Null
try {
    if ($CriarChave) {
        if ((Test-Path -LiteralPath $chave) -or (Test-Path -LiteralPath $segredo)) {
            throw 'Já existem dados de assinatura. Não serão substituídos.'
        }
        New-Item -ItemType Directory -Path $pasta -Force | Out-Null
        $bytes = New-Object byte[] 36
        [Security.Cryptography.RandomNumberGenerator]::Create().GetBytes($bytes)
        $env:BIBLIA_UPLOAD_PASS = [Convert]::ToBase64String($bytes)
        ConvertTo-SecureString $env:BIBLIA_UPLOAD_PASS -AsPlainText -Force |
            ConvertFrom-SecureString | Set-Content -LiteralPath $segredo -Encoding ascii -NoNewline
        keytool -genkeypair -keystore $chave -storetype PKCS12 -storepass:env BIBLIA_UPLOAD_PASS -alias upload `
            -keyalg RSA -keysize 4096 -validity 10950 -dname 'CN=Biblia Traduzida Upload, O=Biblia Traduzida, C=BR'
        if ($LASTEXITCODE -ne 0) { throw 'Falha ao criar a chave de upload.' }
    } else {
        $senha = Get-Content -LiteralPath $segredo -Raw | ConvertTo-SecureString
        $env:BIBLIA_UPLOAD_PASS = [Net.NetworkCredential]::new('', $senha).Password
    }
    jarsigner -keystore $chave -storepass:env BIBLIA_UPLOAD_PASS -sigalg SHA256withRSA -digestalg SHA-256 `
        -signedjar $saida $entrada upload
    if ($LASTEXITCODE -ne 0) { throw 'Falha na assinatura do AAB.' }
    jarsigner -verify -strict -keystore $chave -storepass:env BIBLIA_UPLOAD_PASS $saida upload
    if ($LASTEXITCODE -ne 0) { throw 'Assinatura de upload inválida.' }
    keytool -exportcert -rfc -alias upload -keystore $chave -storepass:env BIBLIA_UPLOAD_PASS `
        -file (Join-Path $destino 'upload-cert.pem')
    if ($LASTEXITCODE -ne 0) { throw 'Falha ao exportar o certificado público.' }
    Get-FileHash -LiteralPath $saida -Algorithm SHA256
} finally {
    $env:BIBLIA_UPLOAD_PASS = $null
}
