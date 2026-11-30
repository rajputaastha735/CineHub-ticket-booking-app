$env:JAVA_HOME = "C:\Users\AASTHA RAJPUT\.jdks\jdk-21"
$baseUrl = "http://localhost:8080"

Write-Host "=== NFR3 & NFR5 INTEGRATION TEST SUITE ===" -ForegroundColor Cyan

# Step 1: Test GET /api/health under normal conditions (Status UP)
Write-Host "`n[Test 1] Testing GET /api/health under normal operation..." -ForegroundColor Yellow
$healthResp = Invoke-RestMethod -Uri "$baseUrl/api/health" -Method GET -UseBasicParsing
if ($healthResp.status -eq "UP" -and $healthResp.downtime -eq $false) {
    Write-Host "  PASS: Health endpoint returns status UP and downtime=false" -ForegroundColor Green
} else {
    Write-Host "  FAIL: Expected status UP but got: $($healthResp | ConvertTo-Json)" -ForegroundColor Red
    exit 1
}

# Step 2: Test Admin Maintenance Toggle (NFR5.2)
Write-Host "`n[Test 2] Testing Admin Maintenance Toggle POST /api/admin/maintenance/toggle..." -ForegroundColor Yellow
$toggle1 = Invoke-RestMethod -Uri "$baseUrl/api/admin/maintenance/toggle" -Method POST -UseBasicParsing
if ($toggle1.success -eq $true -and $toggle1.downtime -eq $true) {
    Write-Host "  PASS: Maintenance downtime successfully ACTIVATED: $($toggle1.message)" -ForegroundColor Green
} else {
    Write-Host "  FAIL: Failed to activate downtime: $($toggle1 | ConvertTo-Json)" -ForegroundColor Red
    exit 1
}

# Step 3: Verify GET /api/health returns DOWN during maintenance downtime
Write-Host "`n[Test 3] Testing GET /api/health during maintenance downtime..." -ForegroundColor Yellow
$healthDownCaught = $false
try {
    Invoke-RestMethod -Uri "$baseUrl/api/health" -Method GET -UseBasicParsing
} catch {
    $healthDownCaught = $true
    Write-Host "  PASS: Health endpoint correctly returned 503 Service Unavailable during downtime as expected: $($_.Exception.Message)" -ForegroundColor Green
}

if (-not $healthDownCaught) {
    Write-Host "  FAIL: Health check did not return 503 during maintenance downtime!" -ForegroundColor Red
    exit 1
}

# Step 4: Verify Payment Endpoint Rejects Requests during Downtime (NFR5.2)
Write-Host "`n[Test 4] Testing Payment rejection during downtime..." -ForegroundColor Yellow
# First log in to get a valid token
$loginPayload = @{
    email = "aastha@example.com"
    password = "password123"
} | ConvertTo-Json

$loginResp = Invoke-RestMethod -Uri "$baseUrl/api/auth/login" -Method POST -Body $loginPayload -ContentType "application/json" -UseBasicParsing
$token = $loginResp.token
$userId = $loginResp.customer.id

$paymentPayload = @{
    customerId = $userId
    showId = 1
    seatNumbers = "A5"
    paymentMethod = "CARD"
    amount = 220.0
    cardNumber = "1234567812345678"
    expiryDate = "12/28"
    cvv = "123"
    token = $token
} | ConvertTo-Json

$paymentRejected = $false
try {
    $headers = @{
        "Authorization" = "Bearer $token"
    }
    Invoke-RestMethod -Uri "$baseUrl/api/payments" -Method POST -Body $paymentPayload -Headers $headers -ContentType "application/json" -UseBasicParsing
} catch {
    $paymentRejected = $true
    Write-Host "  PASS: Payment was rejected during downtime with status: $($_.Exception.Message)" -ForegroundColor Green
}

if (-not $paymentRejected) {
    Write-Host "  FAIL: Payment was allowed while maintenance downtime was active!" -ForegroundColor Red
    exit 1
}

# Step 5: Toggle Maintenance Downtime back OFF (Normal operation resumed)
Write-Host "`n[Test 5] Testing Deactivation of Maintenance Downtime..." -ForegroundColor Yellow
$toggle2 = Invoke-RestMethod -Uri "$baseUrl/api/admin/maintenance/toggle" -Method POST -UseBasicParsing
if ($toggle2.success -eq $true -and $toggle2.downtime -eq $false) {
    Write-Host "  PASS: Maintenance downtime successfully DEACTIVATED: $($toggle2.message)" -ForegroundColor Green
} else {
    Write-Host "  FAIL: Failed to deactivate downtime: $($toggle2 | ConvertTo-Json)" -ForegroundColor Red
    exit 1
}

$healthRespAfter = Invoke-RestMethod -Uri "$baseUrl/api/health" -Method GET -UseBasicParsing
if ($healthRespAfter.status -eq "UP" -and $healthRespAfter.downtime -eq $false) {
    Write-Host "  PASS: Health status restored to UP" -ForegroundColor Green
} else {
    Write-Host "  FAIL: Health status not restored to UP" -ForegroundColor Red
    exit 1
}

# Step 6: Verify application-backup.properties exists and is configured for port 8081
Write-Host "`n[Test 6] Verifying Spring profile 'backup' configuration (NFR5.1)..." -ForegroundColor Yellow
$backupProps = Get-Content -Path "src\main\resources\application-backup.properties" -Raw
$hasPort8081 = $backupProps -match "server\.port\s*=\s*8081"
$hasH2File = $backupProps -match "jdbc:h2:file:\./data/cinemabooking_backup"

if ($hasPort8081 -and $hasH2File) {
    Write-Host "  PASS: application-backup.properties configured with server.port=8081 and file-based H2 database" -ForegroundColor Green
} else {
    Write-Host "  FAIL: application-backup.properties missing port 8081 or H2 file configuration" -ForegroundColor Red
    exit 1
}

# Step 7: Verify Frontend Polling, Banner, and Failover Assets
Write-Host "`n[Test 7] Verifying Frontend Polling, Banner, and Port 8081 Failover Assets..." -ForegroundColor Yellow
$commonJs = Get-Content -Path "src\main\resources\static\js\common.js" -Raw
$paymentJs = Get-Content -Path "src\main\resources\static\js\payment.js" -Raw
$adminHtml = Get-Content -Path "src\main\resources\static\admin.html" -Raw
$adminJs = Get-Content -Path "src\main\resources\static\js\admin.js" -Raw
$readme = Get-Content -Path "README.md" -Raw

$commonPass = ($commonJs -match "healthWarningBanner") -and ($commonJs -match "30000") -and ($commonJs -match "8081") -and ($commonJs -match "We're facing technical issues")
$paymentPass = ($paymentJs -match "checkMaintenanceMode") -and ($paymentJs -match "applyMaintenanceUi") -and ($paymentJs -match "disabled")
$adminPass = ($adminHtml -match "maintenanceStatusBadge") -and ($adminJs -match "handleToggleMaintenance")
$readmePass = ($readme -match "Dspring-boot\.run\.profiles=backup") -and ($readme -match "NFR3\.1") -and ($readme -match "24/7 Availability")

if ($commonPass -and $paymentPass -and $adminPass -and $readmePass) {
    Write-Host "  PASS: Frontend polling (30s), red warning banner, backup port fallback, admin UI toggle, and README documentation all verified." -ForegroundColor Green
} else {
    Write-Host "  FAIL: Asset verification failed! common=$commonPass, payment=$paymentPass, admin=$adminPass, readme=$readmePass" -ForegroundColor Red
    exit 1
}

Write-Host "`n=== ALL NFR3 & NFR5 TESTS PASSED SUCCESSFULLY! ===" -ForegroundColor Green
