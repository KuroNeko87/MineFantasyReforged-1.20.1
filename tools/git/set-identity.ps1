<#
  Sets this repository's commit identity to the maintainer's public GitHub identity. Changes only the repository's own
  config (.git/config); the global git configuration is not touched.

  Usage (from the repository folder):
    powershell -ExecutionPolicy Bypass -File tools\git\set-identity.ps1 [-Email <id>+KuroNeko87@users.noreply.github.com]
#>
param(
  [string] $Email = '3025021+KuroNeko87@users.noreply.github.com'
)
$ErrorActionPreference = 'Stop'
if ($Email -notmatch '^[0-9]+\+KuroNeko87@users\.noreply\.github\.com$') { Write-Host "not a KuroNeko87 GitHub noreply address: $Email" -ForegroundColor Red; exit 2 }
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
& git -C $repo config --local user.name 'KuroNeko87'
if ($LASTEXITCODE -ne 0) { exit 1 }
& git -C $repo config --local user.email $Email
if ($LASTEXITCODE -ne 0) { exit 1 }
Write-Host "repository identity: $(& git -C $repo config --local --get user.name) <$(& git -C $repo config --local --get user.email)>" -ForegroundColor Green
