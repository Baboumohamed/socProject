#!/usr/bin/env bash
set -euo pipefail

BASE_URL="${BASE_URL:-http://localhost:${GATEWAY_PORT:-8080}}"
ADMIN_EMAIL="${AUTOINSPECT_ADMIN_EMAIL:-admin@autoinspect.tn}"
ADMIN_PASSWORD="${AUTOINSPECT_ADMIN_PASSWORD:-AdminChangeMe2026!}"
PASS="SmokeTestPass2026!"
SUFFIX="$(date +%s)"

echo "1. Checking gateway aggregated health & public marketplace (no auth)..."
curl -fsS "$BASE_URL/actuator/health" | grep -q '"grpc-service":"UP"' || curl -fsS "$BASE_URL/actuator/health" | grep -q '"status":"UP"'
PUB_LIST=$(curl -fsS "$BASE_URL/api/public/listings")
FIRST_LID=$(echo "$PUB_LIST" | python3 -c "import sys,json; items=json.load(sys.stdin)['content']; assert len(items)>=1; print(items[0]['id'])")
curl -fsS "$BASE_URL/api/public/listings/${FIRST_LID}" | python3 -c "import sys,json; d=json.load(sys.stdin); assert d.get('contactPhone'), d"
UNAUTH_CODE=$(curl -s -o /dev/null -w "%{http_code}" "$BASE_URL/api/bookings")
[ "$UNAUTH_CODE" = "401" ]

login() {
  curl -fsS -X POST "$BASE_URL/api/auth/login" -H "Content-Type: application/json" \
    -d "{\"email\":\"$1\",\"password\":\"$2\"}" | python3 -c "import sys,json; print(json.load(sys.stdin)['accessToken'])"
}

register_and_login() {
  curl -fsS -o /dev/null -X POST "$BASE_URL/api/auth/register" -H "Content-Type: application/json" \
    -d "{\"email\":\"$1\",\"password\":\"$PASS\",\"role\":\"$2\",\"fullName\":\"Smoke $2\"}"
  login "$1" "$PASS"
}

echo "2. Registering & logging in Buyer, Seller, Garage, Admin..."
BUYER_JWT=$(register_and_login "buyer-${SUFFIX}@test.tn" "BUYER")
SELLER_JWT=$(register_and_login "seller-${SUFFIX}@test.tn" "SELLER")
GARAGE_JWT=$(register_and_login "garage-${SUFFIX}@test.tn" "GARAGE")
ADMIN_JWT=$(login "$ADMIN_EMAIL" "$ADMIN_PASSWORD")

echo "3. Creating vehicle and listing..."
VID=$(curl -fsS -X POST "$BASE_URL/api/vehicles" -H "Authorization: Bearer $SELLER_JWT" -H "Content-Type: application/json" \
  -d "{\"make\":\"Peugeot\",\"model\":\"208\",\"manufacturingYear\":2021,\"registrationNumber\":\"SMK-${SUFFIX}\",\"mileage\":25000,\"fuelType\":\"Petrol\",\"transmission\":\"Manual\",\"location\":\"Tunis\",\"latitude\":36.8,\"longitude\":10.18}" \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")

LID=$(curl -fsS -X POST "$BASE_URL/api/listings" -H "Authorization: Bearer $SELLER_JWT" -H "Content-Type: application/json" \
  -d "{\"vehicleId\":${VID},\"askingPrice\":45000,\"currency\":\"TND\",\"description\":\"Smoke test listing\"}" \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")

echo "4. Onboarding & approving garage (triggers SOAP)..."
GID=$(curl -fsS -X POST "$BASE_URL/api/garages/applications" -H "Authorization: Bearer $GARAGE_JWT" -H "Content-Type: application/json" \
  -d "{\"name\":\"Smoke Garage ${SUFFIX}\",\"address\":\"Lac 1, Tunis\",\"phone\":\"71000111\",\"latitude\":36.82,\"longitude\":10.2}" \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")

curl -fsS -X PATCH "$BASE_URL/api/admin/garages/${GID}/status" -H "Authorization: Bearer $ADMIN_JWT" -H "Content-Type: application/json" \
  -d '{"status":"APPROVED","reviewNotes":"Smoke approved"}' >/dev/null

echo "5. Booking via orchestrator, completing inspection + report + PDF..."
PKG_ID=$(curl -fsS "$BASE_URL/api/packages" | python3 -c "import sys,json; print(json.load(sys.stdin)[0]['id'])")
PREF_AT=$(python3 -c "from datetime import datetime, timedelta, timezone; print((datetime.now(timezone.utc)+timedelta(days=2)).strftime('%Y-%m-%dT%H:00:00Z'))")

TID=$(curl -fsS -X POST "$BASE_URL/api/workflows/bookings" -H "Authorization: Bearer $BUYER_JWT" \
  -H "Content-Type: application/json" -H "Idempotency-Key: smoke-${SUFFIX}" \
  -d "{\"listingId\":${LID},\"packageId\":${PKG_ID},\"garageId\":${GID},\"preferredAt\":\"${PREF_AT}\"}" \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['referenceId'])")

curl -fsS -X POST "$BASE_URL/api/garage/bookings/${TID}/accept" -H "Authorization: Bearer $GARAGE_JWT" >/dev/null
curl -fsS -X POST "$BASE_URL/api/garage/bookings/${TID}/start" -H "Authorization: Bearer $GARAGE_JWT" >/dev/null

curl -fsS -X PUT "$BASE_URL/api/bookings/${TID}/report" -H "Authorization: Bearer $GARAGE_JWT" -H "Content-Type: application/json" \
  -d '{"inspectorName":"Inspector Ali","overallVerdict":"PASS","summary":"Smoke test OK","findings":[{"categoryCode":"ENGINE","conditionRating":"GOOD","observations":"Clean"},{"categoryCode":"BRAKES","conditionRating":"GOOD","observations":"OK"}]}' >/dev/null
curl -fsS -X POST "$BASE_URL/api/workflows/reports/${TID}/complete" -H "Authorization: Bearer $GARAGE_JWT" >/dev/null

PDF_TMP=$(mktemp)
curl -fsS "$BASE_URL/api/bookings/${TID}/report/pdf" -H "Authorization: Bearer $BUYER_JWT" -o "$PDF_TMP"
head -c 4 "$PDF_TMP" | grep -q "%PDF"
rm -f "$PDF_TMP"

echo "6. Uploading document to document-service + signed download..."
PNG_TMP=$(mktemp /tmp/smoke-XXXX.png)
python3 -c "open('$PNG_TMP','wb').write(b'\x89PNG\r\n\x1a\n\x00\x00\x00\rIHDR')"
DOC_ID=$(curl -fsS -X POST "$BASE_URL/api/documents" -H "Authorization: Bearer $SELLER_JWT" -F "file=@${PNG_TMP}" -F "category=VEHICLE_PHOTO" \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")
rm -f "$PNG_TMP"
DL_PATH=$(curl -fsS -X POST "$BASE_URL/api/documents/${DOC_ID}/signed-url" -H "Authorization: Bearer $SELLER_JWT" \
  | python3 -c "import sys,json; print(json.load(sys.stdin)['url'])")
curl -fsS -o /dev/null "$BASE_URL${DL_PATH}"

echo "7. Checking notifications, SOAP WSDL, GraphQL, and gRPC health..."
NOTIF_JSON=$(curl -fsS "$BASE_URL/api/notifications" -H "Authorization: Bearer $BUYER_JWT")
echo "$NOTIF_JSON" | python3 -c "import sys,json; d=json.load(sys.stdin); assert 'items' in d and len(d['items']) >= 1, d"
WSDL_XML=$(curl -fsS "$BASE_URL/ws/garageVerification.wsdl")
echo "$WSDL_XML" | grep -q "GarageVerificationPort"
GQL_JSON=$(curl -fsS -X POST "$BASE_URL/graphql" -H "Content-Type: application/json" -d '{"query":"{ listings { id askingPrice } }"}')
echo "$GQL_JSON" | grep -q "listings"
HEALTH_JSON=$(curl -fsS "$BASE_URL/actuator/health")
echo "$HEALTH_JSON" | grep -q '"grpc-service":"UP"'

echo "SMOKE TEST PASSED!"
