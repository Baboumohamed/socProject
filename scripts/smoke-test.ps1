$ErrorActionPreference = "Stop"
$BaseUrl = if ($env:BASE_URL) { $env:BASE_URL } else { "http://localhost:8080" }
$AdminEmail = if ($env:AUTOINSPECT_ADMIN_EMAIL) { $env:AUTOINSPECT_ADMIN_EMAIL } else { "admin@autoinspect.tn" }
$AdminPassword = if ($env:AUTOINSPECT_ADMIN_PASSWORD) { $env:AUTOINSPECT_ADMIN_PASSWORD } else { "AdminChangeMe2026!" }
$Pass = "SmokeTestPass2026!"
$Suffix = [DateTimeOffset]::UtcNow.ToUnixTimeSeconds()

function Login($Email, $Password) {
  $res = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/auth/login" -ContentType "application/json" -Body (@{email=$Email;password=$Password} | ConvertTo-Json)
  return $res.accessToken
}

function RegisterAndLogin($Email, $Role) {
  Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/auth/register" -ContentType "application/json" -Body (@{email=$Email;password=$Pass;role=$Role;fullName="Smoke $Role"} | ConvertTo-Json) | Out-Null
  return Login $Email $Pass
}

Invoke-RestMethod -Uri "$BaseUrl/actuator/health" | Out-Null
$BuyerJwt = RegisterAndLogin "buyer-$Suffix@test.tn" "BUYER"
$SellerJwt = RegisterAndLogin "seller-$Suffix@test.tn" "SELLER"
$GarageJwt = RegisterAndLogin "garage-$Suffix@test.tn" "GARAGE"
$AdminJwt = Login $AdminEmail $AdminPassword

$V = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/vehicles" -Headers @{Authorization="Bearer $SellerJwt"} -ContentType "application/json" -Body (@{make="Peugeot";model="208";manufacturingYear=2021;registrationNumber="SMK-$Suffix";mileage=25000;fuelType="Petrol";transmission="Manual";location="Tunis";latitude=36.8;longitude=10.18} | ConvertTo-Json)
$L = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/listings" -Headers @{Authorization="Bearer $SellerJwt"} -ContentType "application/json" -Body (@{vehicleId=$V.id;askingPrice=45000;currency="TND";description="Smoke"} | ConvertTo-Json)
$G = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/garages/applications" -Headers @{Authorization="Bearer $GarageJwt"} -ContentType "application/json" -Body (@{name="Smoke Garage $Suffix";address="Tunis";phone="71000111";latitude=36.82;longitude=10.2} | ConvertTo-Json)
Invoke-RestMethod -Method Patch -Uri "$BaseUrl/api/admin/garages/$($G.id)/status" -Headers @{Authorization="Bearer $AdminJwt"} -ContentType "application/json" -Body '{"status":"APPROVED"}' | Out-Null

$Pkg = (Invoke-RestMethod -Uri "$BaseUrl/api/packages")[0]
$Pref = (Get-Date).ToUniversalTime().AddDays(2).ToString("yyyy-MM-ddTHH:00:00Z")
$Wf = Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/workflows/bookings" -Headers @{Authorization="Bearer $BuyerJwt";"Idempotency-Key"="smoke-$Suffix"} -ContentType "application/json" -Body (@{listingId=$L.id;packageId=$Pkg.id;garageId=$G.id;preferredAt=$Pref} | ConvertTo-Json)
$Tid = $Wf.referenceId
Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/garage/bookings/$Tid/accept" -Headers @{Authorization="Bearer $GarageJwt"} | Out-Null
Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/garage/bookings/$Tid/start" -Headers @{Authorization="Bearer $GarageJwt"} | Out-Null
Invoke-RestMethod -Method Put -Uri "$BaseUrl/api/bookings/$Tid/report" -Headers @{Authorization="Bearer $GarageJwt"} -ContentType "application/json" -Body '{"inspectorName":"Ali","overallVerdict":"PASS","summary":"OK","findings":[{"categoryCode":"ENGINE","conditionRating":"GOOD","observations":"OK"}]}' | Out-Null
Invoke-RestMethod -Method Post -Uri "$BaseUrl/api/workflows/reports/$Tid/complete" -Headers @{Authorization="Bearer $GarageJwt"} | Out-Null
Invoke-RestMethod -Uri "$BaseUrl/ws/garageVerification.wsdl" | Out-Null
Invoke-RestMethod -Method Post -Uri "$BaseUrl/graphql" -ContentType "application/json" -Body '{"query":"{ listings { id } }"}' | Out-Null
Write-Host "SMOKE TEST PASSED!"
