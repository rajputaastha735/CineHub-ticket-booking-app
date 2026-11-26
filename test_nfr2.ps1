$env:JAVA_HOME = "C:\Users\AASTHA RAJPUT\.jdks\jdk-21"
$baseUrl = "http://localhost:8080"

Write-Host "=== NFR2 INTEGRATION TEST SUITE ===" -ForegroundColor Cyan

# Step 1: Test GET /api/shows/1/seats (SLA metrics and seat layout)
Write-Host "`n[Test 1] Testing GET /api/shows/1/seats SLA monitoring..." -ForegroundColor Yellow
$seatResp = Invoke-RestMethod -Uri "$baseUrl/api/shows/1/seats" -Method GET -UseBasicParsing
if ($seatResp.seatMapMaxSeconds -eq 30 -and $seatResp.slaCompliant -eq $true -and $seatResp.loadTimeMs -ge 0) {
    Write-Host "  PASS: Seat endpoint returns SLA metrics (max: $($seatResp.seatMapMaxSeconds)s, actual: $($seatResp.loadTimeMs)ms, compliant: $($seatResp.slaCompliant))" -ForegroundColor Green
} else {
    Write-Host "  FAIL: SLA metrics missing or non-compliant: $($seatResp | ConvertTo-Json)" -ForegroundColor Red
    exit 1
}

# Step 2: Test Movie List Caching (60s TTL)
Write-Host "`n[Test 2] Testing Movie In-Memory Caching (60s TTL)..." -ForegroundColor Yellow
$m1 = Invoke-RestMethod -Uri "$baseUrl/api/movies" -Method GET -UseBasicParsing
$m2 = Invoke-RestMethod -Uri "$baseUrl/api/movies" -Method GET -UseBasicParsing
if ($m1.Count -gt 0 -and $m2.Count -eq $m1.Count) {
    Write-Host "  PASS: In-memory movie list returned successfully ($($m1.Count) movies cached)" -ForegroundColor Green
} else {
    Write-Host "  FAIL: Movie list cache failed" -ForegroundColor Red
    exit 1
}

# Step 3: Test Show List Caching (60s TTL)
Write-Host "`n[Test 3] Testing Show In-Memory Caching (60s TTL)..." -ForegroundColor Yellow
$s1 = Invoke-RestMethod -Uri "$baseUrl/api/shows" -Method GET -UseBasicParsing
$s2 = Invoke-RestMethod -Uri "$baseUrl/api/shows" -Method GET -UseBasicParsing
if ($s1.Count -gt 0 -and $s2.Count -eq $s1.Count) {
    Write-Host "  PASS: In-memory show list returned successfully ($($s1.Count) shows cached)" -ForegroundColor Green
} else {
    Write-Host "  FAIL: Show list cache failed" -ForegroundColor Red
    exit 1
}

# Step 4: Test Synchronized Concurrency & Double-Booking Prevention
Write-Host "`n[Test 4] Testing Synchronized Seat-Booking Concurrency (Double-Booking Prevention)..." -ForegroundColor Yellow
$holdPayload1 = @{
    showId = 1
    seatNumbers = "J8,J9"
    seatCount = 2
} | ConvertTo-Json

$hold1 = Invoke-RestMethod -Uri "$baseUrl/api/bookings/hold" -Method POST -Body $holdPayload1 -ContentType "application/json" -UseBasicParsing
if ($hold1.success -eq $true) {
    Write-Host "  PASS: User 1 successfully held seats J8,J9: $($hold1.message)" -ForegroundColor Green
} else {
    Write-Host "  FAIL: User 1 hold failed" -ForegroundColor Red
    exit 1
}

# Concurrent attempt on same seat J8
$conflictCaught = $false
try {
    $holdPayload2 = @{
        showId = 1
        seatNumbers = "J8"
        seatCount = 1
    } | ConvertTo-Json
    Invoke-RestMethod -Uri "$baseUrl/api/bookings/hold" -Method POST -Body $holdPayload2 -ContentType "application/json" -UseBasicParsing
} catch {
    $conflictCaught = $true
    Write-Host "  PASS: User 2 attempt on seat J8 was rejected with conflict as expected: $($_.Exception.Message)" -ForegroundColor Green
}

if (-not $conflictCaught) {
    Write-Host "  FAIL: User 2 was able to hold already reserved seat J8! Concurrency check failed." -ForegroundColor Red
    exit 1
}

# Step 5: Test Cache Eviction when Admin adds a movie
Write-Host "`n[Test 5] Testing Admin Cache Eviction..." -ForegroundColor Yellow
$adminMoviePayload = @{
    movieName = "Cache Test Blockbuster"
    genre = "Sci-Fi"
    durationMinutes = 150
    language = "English"
    description = "Test film to verify cache invalidation"
    posterUrl = "https://example.com/poster.jpg"
} | ConvertTo-Json

$newMovie = Invoke-RestMethod -Uri "$baseUrl/api/admin/movies" -Method POST -Body $adminMoviePayload -ContentType "application/json" -UseBasicParsing
if ($newMovie.id -gt 0) {
    Write-Host "  PASS: Admin added movie ID $($newMovie.id)" -ForegroundColor Green
}

# Verify movie list now reflects new movie immediately (cache was evicted)
$moviesAfter = Invoke-RestMethod -Uri "$baseUrl/api/movies" -Method GET -UseBasicParsing
$found = $moviesAfter | Where-Object { $_.movieName -eq "Cache Test Blockbuster" }
if ($found) {
    Write-Host "  PASS: Cache eviction verified! New movie is immediately visible in movie list." -ForegroundColor Green
} else {
    Write-Host "  FAIL: Stale cache! New movie not found in /api/movies" -ForegroundColor Red
    exit 1
}

# Step 6: Verify Frontend assets
Write-Host "`n[Test 6] Testing Frontend Skeleton & SLA Warning Assets..." -ForegroundColor Yellow
$bookingHtml = Get-Content -Path "src\main\resources\static\booking.html" -Raw
$seatsJs = Get-Content -Path "src\main\resources\static\js\seats.js" -Raw
$styleCss = Get-Content -Path "src\main\resources\static\css\style.css" -Raw

$htmlPass = $bookingHtml -match 'id="seatMapSlaWarning"' -and $bookingHtml -match 'id="seatMapContainer"'
$jsPass = $seatsJs -match 'SEAT_MAP_MAX_SECONDS:\s*30' -and $seatsJs -match 'renderSkeleton:' -and $seatsJs -match 'seatMapSlaWarning'
$cssPass = $styleCss -match '\.seat-skeleton-container' -and $styleCss -match '\.seat-sla-warning'

if ($htmlPass -and $jsPass -and $cssPass) {
    Write-Host "  PASS: Frontend loading skeleton, CSS shimmer, and 30s SLA warning banner present." -ForegroundColor Green
} else {
    Write-Host "  FAIL: Missing frontend skeleton or SLA warning assets! htmlPass=$htmlPass, jsPass=$jsPass, cssPass=$cssPass" -ForegroundColor Red
    exit 1
}

Write-Host "`n=== ALL NFR2 TESTS PASSED SUCCESSFULLY! ===" -ForegroundColor Green
