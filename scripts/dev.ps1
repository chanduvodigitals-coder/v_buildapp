param(
    [ValidateSet("setup", "db-reset", "media", "dev", "start", "test", "smoke")]
    [string]$Task = "dev"
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$Backend = Join-Path $Root "backend"

Push-Location $Backend
try {
    switch ($Task) {
        "setup" {
            if (-not (Test-Path ".env")) {
                Copy-Item ".env.example" ".env"
                $a = node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"
                $r = node -e "console.log(require('crypto').randomBytes(48).toString('hex'))"
                $content = Get-Content ".env" -Raw
                $content = $content -replace "JWT_ACCESS_SECRET=.*", "JWT_ACCESS_SECRET=$a"
                $content = $content -replace "JWT_REFRESH_SECRET=.*", "JWT_REFRESH_SECRET=$r"
                Set-Content ".env" -Value $content -NoNewline
                Write-Host "[setup] Created backend/.env with random JWT secrets."
            }
            & npm.cmd install
            & node scripts/generate-media.js
        }
        "db-reset" {
            & node db/migrate.js
            if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
            & node db/seed.js
            if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
        }
        "media" {
            & node scripts/generate-media.js
        }
        "dev" {
            & node --watch src/server.js
        }
        "start" {
            & node src/server.js
        }
        "test" {
            & npm.cmd test
        }
        "smoke" {
            Invoke-RestMethod -Uri "http://localhost:4000/api/v1/health" | ConvertTo-Json -Depth 5
        }
    }
} finally {
    Pop-Location
}
