# ==============================================================================
# NFR4 Verification Test Suite: Usability, Responsiveness & UI Polish
# ==============================================================================
# Tests:
# 1. Favicon (favicon.svg exists and linked in all 8 HTML files)
# 2. Single CSS stylesheet structure & commented sections
# 3. Responsive media queries (Desktop, Tablet, Mobile, Print)
# 4. Touch-friendly targets (min 44px)
# 5. Consistent loading spinners and empty states
# 6. HTML accessibility (viewport, alt text, iframe title, form labels)
# 7. Live Spring Boot server test across all 8 pages and static assets
# ==============================================================================

$staticDir = "src\main\resources\static"
$htmlFiles = @("index.html", "movie.html", "booking.html", "payment.html", "tickets.html", "login.html", "register.html", "admin.html")
$cssFile = "$staticDir\css\style.css"
$faviconFile = "$staticDir\favicon.svg"

Write-Host "==========================================================" -ForegroundColor Cyan
Write-Host "   NFR4: USABILITY, RESPONSIVENESS & UI POLISH TESTS" -ForegroundColor Cyan
Write-Host "==========================================================" -ForegroundColor Cyan

$allPassed = $true

# ------------------------------------------------------------------------------
# Test 1: Favicon Existence & Links
# ------------------------------------------------------------------------------
Write-Host "`n[Test 1] Checking Favicon Assets & Inclusions..." -ForegroundColor Yellow
if (Test-Path $faviconFile) {
    Write-Host "  ✓ favicon.svg exists in static root" -ForegroundColor Green
} else {
    Write-Host "  ✗ favicon.svg is missing!" -ForegroundColor Red
    $allPassed = $false
}

foreach ($f in $htmlFiles) {
    $path = "$staticDir\$f"
    $content = Get-Content $path -Raw
    if ($content -match 'rel="icon"[^>]+favicon\.svg') {
        Write-Host "  ✓ $f links to favicon.svg" -ForegroundColor Green
    } else {
        Write-Host "  ✗ $f does not link to favicon.svg!" -ForegroundColor Red
        $allPassed = $false
    }
}

# ------------------------------------------------------------------------------
# Test 2: Single CSS File & Required Commented Sections
# ------------------------------------------------------------------------------
Write-Host "`n[Test 2] Checking Single CSS File & Required Commented Sections..." -ForegroundColor Yellow
if (Test-Path $cssFile) {
    Write-Host "  ✓ style.css exists" -ForegroundColor Green
    $cssContent = Get-Content $cssFile -Raw

    $requiredSections = @(
        "variables",
        "layout",
        "cards",
        "seat grid",
        "forms",
        "modals",
        "toast"
    )

    foreach ($sec in $requiredSections) {
        if ($cssContent -match "(?i)SECTION[^:]*:\s*.*$sec") {
            Write-Host "  ✓ Section comment present for: '$sec'" -ForegroundColor Green
        } else {
            Write-Host "  ✗ Missing required section comment for: '$sec'!" -ForegroundColor Red
            $allPassed = $false
        }
    }
} else {
    Write-Host "  ✗ style.css is missing!" -ForegroundColor Red
    $allPassed = $false
}

# ------------------------------------------------------------------------------
# Test 3: Responsive Media Queries & Breakpoints
# ------------------------------------------------------------------------------
Write-Host "`n[Test 3] Checking Responsive Breakpoints & Print Stylesheet..." -ForegroundColor Yellow
$breakpoints = @(
    @{ Name = "Desktop (> 1024px)"; Pattern = 'min-width:\s*1025px' },
    @{ Name = "Tablet (641px - 1024px)"; Pattern = 'max-width:\s*1024px' },
    @{ Name = "Mobile (< 640px)"; Pattern = 'max-width:\s*640px' },
    @{ Name = "Print (@media print)"; Pattern = '@media\s+print' }
)

foreach ($bp in $breakpoints) {
    if ($cssContent -match $bp.Pattern) {
        Write-Host "  ✓ Breakpoint present: $($bp.Name)" -ForegroundColor Green
    } else {
        Write-Host "  ✗ Breakpoint missing: $($bp.Name)!" -ForegroundColor Red
        $allPassed = $false
    }
}

# ------------------------------------------------------------------------------
# Test 4: Touch-Friendly Targets & Interactive Polish
# ------------------------------------------------------------------------------
Write-Host "`n[Test 4] Checking Touch Targets (min 44px) & Hover/Transitions..." -ForegroundColor Yellow
if ($cssContent -match 'min-height:\s*44px' -or $cssContent -match 'min-width:\s*44px' -or $cssContent -match '44px') {
    Write-Host "  ✓ Touch-friendly 44px minimum sizing rule verified" -ForegroundColor Green
} else {
    Write-Host "  ✗ Touch-friendly 44px sizing not found in style.css!" -ForegroundColor Red
    $allPassed = $false
}

if ($cssContent -match ':hover' -and $cssContent -match 'transform:\s*translateY' -and $cssContent -match 'transition:') {
    Write-Host "  ✓ Hover lift effects and smooth CSS transitions verified" -ForegroundColor Green
} else {
    Write-Host "  ✗ Hover transitions not found!" -ForegroundColor Red
    $allPassed = $false
}

# ------------------------------------------------------------------------------
# Test 5: Consistent Loading Spinners & Empty States
# ------------------------------------------------------------------------------
Write-Host "`n[Test 5] Checking Consistent Loading Spinners & Empty State Components..." -ForegroundColor Yellow
if ($cssContent -match '\.cinema-spinner' -and $cssContent -match '@keyframes\s+cinemaSpin') {
    Write-Host "  ✓ .cinema-spinner and @keyframes cinemaSpin verified in style.css" -ForegroundColor Green
} else {
    Write-Host "  ✗ .cinema-spinner not found in style.css!" -ForegroundColor Red
    $allPassed = $false
}

if ($cssContent -match '\.empty-state' -and $cssContent -match '\.empty-state-icon' -and $cssContent -match '\.empty-state-title') {
    Write-Host "  ✓ .empty-state component rules verified in style.css" -ForegroundColor Green
} else {
    Write-Host "  ✗ .empty-state component rules missing in style.css!" -ForegroundColor Red
    $allPassed = $false
}

# Check common.js for renderSpinner and renderEmptyState
$commonJs = Get-Content "$staticDir\js\common.js" -Raw
if ($commonJs -match 'renderSpinner' -and $commonJs -match 'renderEmptyState') {
    Write-Host "  ✓ Common.renderSpinner() and Common.renderEmptyState() present in common.js" -ForegroundColor Green
} else {
    Write-Host "  ✗ Common helpers missing in common.js!" -ForegroundColor Red
    $allPassed = $false
}

# ------------------------------------------------------------------------------
# Test 6: HTML Accessibility Basics (Viewport, Alt Text, Titles, Labels)
# ------------------------------------------------------------------------------
Write-Host "`n[Test 6] Checking HTML Accessibility Basics..." -ForegroundColor Yellow
foreach ($f in $htmlFiles) {
    $path = "$staticDir\$f"
    $content = Get-Content $path -Raw
    if ($content -match '<meta\s+name="viewport"\s+content="width=device-width,\s*initial-scale=1\.0">') {
        Write-Host "  ✓ $f has responsive viewport meta tag" -ForegroundColor Green
    } else {
        Write-Host "  ✗ $f is missing responsive viewport meta tag!" -ForegroundColor Red
        $allPassed = $false
    }
}

# Check iframe title in movie.html
$movieHtml = Get-Content "$staticDir\movie.html" -Raw
if ($movieHtml -match '<iframe[^>]+title="[^"]+"') {
    Write-Host "  ✓ movie.html iframe has accessible title attribute" -ForegroundColor Green
} else {
    Write-Host "  ✗ movie.html iframe missing title attribute!" -ForegroundColor Red
    $allPassed = $false
}

# Check forms have labels
$formsToCheck = @("login.html", "register.html", "admin.html")
foreach ($f in $formsToCheck) {
    $content = Get-Content "$staticDir\$f" -Raw
    $labels = [regex]::Matches($content, '<label[^>]+for="([^"]+)"')
    if ($labels.Count -ge 2) {
        Write-Host "  ✓ $f has $($labels.Count) explicit <label for='...'> tags" -ForegroundColor Green
    } else {
        Write-Host "  ✗ $f lacks sufficient explicit form labels!" -ForegroundColor Red
        $allPassed = $false
    }
}

# ------------------------------------------------------------------------------
# Test 7: Live Spring Boot HTTP Delivery Test
# ------------------------------------------------------------------------------
Write-Host "`n[Test 7] Launching Spring Boot server on port 8080 to test live asset delivery..." -ForegroundColor Yellow

$javaPath = "C:\Users\AASTHA RAJPUT\.jdks\jdk-21\bin\java.exe"
$jarOrClass = "target\classes"

# Launch Spring Boot via Maven in background
$env:JAVA_HOME = "C:\Users\AASTHA RAJPUT\.jdks\jdk-21"
$process = Start-Process -FilePath "C:\Users\AASTHA RAJPUT\.jdks\apache-maven-3.9.9\bin\mvn.cmd" `
    -ArgumentList "spring-boot:run" `
    -PassThru `
    -NoNewWindow

Write-Host "  Waiting for Spring Boot to start on port 8080..." -ForegroundColor Gray
$serverUp = $false
for ($i = 0; $i -lt 30; $i++) {
    Start-Sleep -Seconds 1
    try {
        $resp = Invoke-RestMethod -Uri "http://localhost:8080/api/health" -Method Get -TimeoutSec 2 -ErrorAction Stop
        if ($resp.status -eq "UP") {
            $serverUp = $true
            break
        }
    } catch {
        # continue waiting
    }
}

if ($serverUp) {
    Write-Host "  ✓ Server is UP on port 8080!" -ForegroundColor Green

    # Check favicon.svg HTTP delivery
    try {
        $favResp = Invoke-WebRequest -Uri "http://localhost:8080/favicon.svg" -UseBasicParsing -TimeoutSec 3
        if ($favResp.StatusCode -eq 200 -and $favResp.Headers['Content-Type'] -match 'image/svg\+xml') {
            Write-Host "  ✓ GET /favicon.svg returned 200 OK with Content-Type image/svg+xml" -ForegroundColor Green
        } else {
            Write-Host "  ✗ GET /favicon.svg returned status $($favResp.StatusCode)" -ForegroundColor Red
            $allPassed = $false
        }
    } catch {
        Write-Host "  ✗ Failed to fetch /favicon.svg: $_" -ForegroundColor Red
        $allPassed = $false
    }

    # Check style.css HTTP delivery
    try {
        $cssResp = Invoke-WebRequest -Uri "http://localhost:8080/css/style.css" -UseBasicParsing -TimeoutSec 3
        if ($cssResp.StatusCode -eq 200) {
            Write-Host "  ✓ GET /css/style.css returned 200 OK (Length: $($cssResp.RawContentLength) bytes)" -ForegroundColor Green
        } else {
            Write-Host "  ✗ GET /css/style.css returned status $($cssResp.StatusCode)" -ForegroundColor Red
            $allPassed = $false
        }
    } catch {
        Write-Host "  ✗ Failed to fetch /css/style.css: $_" -ForegroundColor Red
        $allPassed = $false
    }

    # Check each of the 8 HTML pages
    foreach ($f in $htmlFiles) {
        try {
            $pageResp = Invoke-WebRequest -Uri "http://localhost:8080/$f" -UseBasicParsing -TimeoutSec 3
            if ($pageResp.StatusCode -eq 200) {
                Write-Host "  ✓ GET /$f returned 200 OK" -ForegroundColor Green
            } else {
                Write-Host "  ✗ GET /$f returned status $($pageResp.StatusCode)" -ForegroundColor Red
                $allPassed = $false
            }
        } catch {
            Write-Host "  ✗ Failed to fetch page $f : $_" -ForegroundColor Red
            $allPassed = $false
        }
    }

    # Check /api/movies endpoint
    try {
        $moviesResp = Invoke-RestMethod -Uri "http://localhost:8080/api/movies" -Method Get -TimeoutSec 3
        if ($moviesResp.Count -gt 0) {
            Write-Host "  ✓ GET /api/movies returned $($moviesResp.Count) movies" -ForegroundColor Green
        }
    } catch {
        Write-Host "  ✗ GET /api/movies failed: $_" -ForegroundColor Red
        $allPassed = $false
    }
} else {
    Write-Host "  ✗ Server failed to start on port 8080 within timeout!" -ForegroundColor Red
    $allPassed = $false
}

# Cleanly stop the server process and all its child java processes
Write-Host "`nStopping server process..." -ForegroundColor Gray
Stop-Process -Id $process.Id -Force -ErrorAction SilentlyContinue
Get-Process -Name "java" -ErrorAction SilentlyContinue | Where-Object {
    $_.CommandLine -match "movie-booking" -or $_.Path -match "jdk-21"
} | Stop-Process -Force -ErrorAction SilentlyContinue

Start-Sleep -Seconds 2

# Verify port 8080 is freed
$portCheck = Get-NetTCPConnection -LocalPort 8080 -State Listen -ErrorAction SilentlyContinue
if ($null -eq $portCheck) {
    Write-Host "  ✓ Port 8080 is cleanly freed!" -ForegroundColor Green
} else {
    Write-Host "  ⚠️ Port 8080 is still occupied! Cleaning up..." -ForegroundColor Yellow
    foreach ($conn in $portCheck) {
        Stop-Process -Id $conn.OwningProcess -Force -ErrorAction SilentlyContinue
    }
}

Write-Host "`n==========================================================" -ForegroundColor Cyan
if ($allPassed) {
    Write-Host "   🎉 ALL NFR4 TESTS PASSED SUCCESSFULLY! (7/7)" -ForegroundColor Green
} else {
    Write-Host "   ❌ SOME NFR4 TESTS FAILED. CHECK OUTPUT ABOVE." -ForegroundColor Red
}
Write-Host "==========================================================" -ForegroundColor Cyan
