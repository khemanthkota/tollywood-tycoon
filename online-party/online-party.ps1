# Cinema Tycoon online party: test on this laptop, or put the TEST server on Cloudflare. Double-click Online-Party.cmd.
# No passwords or keys are stored here. Wrangler signs in through the browser and keeps its login outside this folder.
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$worker = 'cinema-tycoon-party-test'

function Need($command, $where) {
  if (-not (Get-Command $command -ErrorAction SilentlyContinue)) { Write-Host "$command is missing. Install it from $where, then try again." -ForegroundColor Yellow; exit 1 }
}
function Run([string]$command) { cmd /c $command; if ($LASTEXITCODE -ne 0) { throw "This step failed: $command" } }

Need 'node' 'https://nodejs.org'
if (-not (Test-Path 'node_modules')) { Write-Host 'First start: getting the tools...'; Run 'npm ci' }

Write-Host ''
Write-Host '  1  Try it on this laptop (nothing goes online)'
Write-Host '  2  Run all server tests (about 2 minutes)'
Write-Host '  3  Put the TEST server online, on your Cloudflare account'
Write-Host '  4  Check the online test server'
$choice = Read-Host 'Type 1, 2, 3 or 4'

switch ($choice) {
  '1' {
    Write-Host ''
    Write-Host 'Host:   http://127.0.0.1:8795/party-modes.html?host=1'
    Write-Host 'TV:     http://127.0.0.1:8795/tv'
    Write-Host 'BlueStacks or an emulator: Play Online, Test server, http://10.0.2.2:8795'
    Write-Host 'Press Ctrl+C to stop.'
    Start-Job { Start-Sleep 12; Start-Process 'http://127.0.0.1:8795/party-modes.html?host=1' } | Out-Null
    Run 'npm run dev'
  }
  '2' { Run 'npm test' }
  '3' {
    Run 'node prepare.mjs'
    Write-Host ''
    Run 'npx wrangler whoami'
    Write-Host ''
    Write-Host "This puts '$worker' on the internet, on the account shown above." -ForegroundColor Yellow
    Write-Host 'It is a new Worker with its own name. It does not change your other Workers and does not turn on a paid plan.'
    Write-Host 'If no account is shown, close this window, run "npx wrangler login" here, and start again.'
    if ((Read-Host 'Type YES to continue') -cne 'YES') { Write-Host 'Nothing was changed.'; exit 0 }
    cmd /c 'npx wrangler deploy' | Tee-Object -Variable output
    if ($LASTEXITCODE -ne 0) { throw 'Cloudflare did not accept the server. Copy the red text above and send it to Claude.' }
    $address = [regex]::Match(($output -join "`n"), 'https://[a-z0-9.-]+\.workers\.dev').Value
    if (-not $address) { Write-Host 'The server is online. Its address is in the text above.'; exit 0 }
    New-Item -ItemType Directory -Force '.wrangler' | Out-Null
    Set-Content -Path '.wrangler\test-server.txt' -Value $address
    Start-Sleep 5
    cmd /c "node smoke.mjs $address"
    Write-Host ''
    Write-Host "Test server: $address" -ForegroundColor Green
    Write-Host 'Send this address to Claude, so the next test app connects to it by itself.'
  }
  '4' {
    $saved = if (Test-Path '.wrangler\test-server.txt') { (Get-Content '.wrangler\test-server.txt' -Raw).Trim() } else { Read-Host 'Address of the test server (https://...workers.dev)' }
    cmd /c "node smoke.mjs $saved"
  }
  default { Write-Host 'Nothing was started.' }
}
