<#
  Commits the pending change set of this repository.

  The change set's commit message is written to `.commitmsg` in the repository root (the file is git-ignored). This
  script, run by the maintainer, checks the repository-local identity and the message, stages everything not ignored,
  commits with that message and deletes the message file. Nothing is pushed.

  Requirements:
    - the repository's own config (not the global one) sets user.name KuroNeko87 and a GitHub noreply e-mail
      (tools\git\set-identity.ps1 does that);
    - the message has no co-author, session or generator trailers.

  Usage (from the repository folder):
    powershell -ExecutionPolicy Bypass -File tools\git\commit-pending.ps1
#>
$ErrorActionPreference = 'Stop'

if (-not (Get-Command git -ErrorAction SilentlyContinue)) { Write-Host 'git is not on PATH.' -ForegroundColor Red; exit 2 }
$repo = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$msg = Join-Path $repo '.commitmsg'
if (-not (Test-Path $msg)) { Write-Host 'No pending commit message (.commitmsg): nothing to do.'; exit 0 }

Push-Location $repo
try {
  $name = (& git config --local --get user.name)
  $mail = (& git config --local --get user.email)
  if ($name -ne 'KuroNeko87' -or $mail -notmatch '@users\.noreply\.github\.com$') {
    throw "repository identity is '$name <$mail>'; run tools\git\set-identity.ps1 first (it changes only this repository's config)"
  }
  $text = Get-Content -Raw $msg
  if ($text -match '(?im)^(co-authored-by|[a-z]+-session|generated with)') { throw '.commitmsg contains a co-author, session or generator trailer' }

  & git add -A
  if ($LASTEXITCODE -ne 0) { throw 'git add failed' }
  $staged = @(& git diff --cached --name-only)
  $localOnly = @($staged | Where-Object { $_ -match '^\.local/|(^|/)\.commitmsg$' })
  if ($localOnly.Count -gt 0) {
    & git reset -q
    throw "local-only files would be committed: $($localOnly -join ', ')"
  }
  if ($staged.Count -eq 0) {
    Write-Host 'Nothing changed since the last commit; message discarded.' -ForegroundColor Yellow
    Remove-Item $msg
    exit 0
  }
  & git commit -q -F $msg
  if ($LASTEXITCODE -ne 0) { throw 'git commit failed' }
  Remove-Item $msg
  Write-Host "committed on $(& git symbolic-ref --short HEAD): $(& git log -1 --format='%h %s')" -ForegroundColor Green
  Write-Host "$(& git show --stat --format='' HEAD | Select-Object -Last 1)"
} catch {
  Write-Host "$($_.Exception.Message); the message file is kept" -ForegroundColor Red
  exit 1
} finally { Pop-Location }
