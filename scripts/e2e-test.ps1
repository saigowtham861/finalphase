# End-to-end smoke test: restaurant -> cart -> order -> accept -> dispatch -> pickup -> deliver -> review
# Usage (PowerShell):  .\scripts\e2e-test.ps1 -Base http://localhost:8081
# Needs: app running, Redis running, dev OTP mode (OTP = 123456).
param([string]$Base = "http://localhost:8081")
$ErrorActionPreference = "Stop"

function Api([string]$Method, [string]$Path, $Body = $null, [string]$Token = "", [hashtable]$Extra = @{}) {
  $headers = @{}
  if ($Token) { $headers["Authorization"] = "Bearer $Token" }
  foreach ($k in $Extra.Keys) { $headers[$k] = $Extra[$k] }
  $p = @{ Method = $Method; Uri = "$Base$Path"; Headers = $headers; ContentType = "application/json" }
  if ($null -ne $Body) { $p.Body = ($Body | ConvertTo-Json -Depth 8) }
  Invoke-RestMethod @p
}
function Login([string]$Phone, [string]$Name, [string]$Role) {
  Api POST "/api/v1/auth/request-otp" @{ phone = $Phone } | Out-Null
  (Api POST "/api/v1/auth/verify-otp" @{ phone = $Phone; otp = "123456"; name = $Name; role = $Role }).accessToken
}
function Step([string]$Text) { Write-Host ""; Write-Host "== $Text" -ForegroundColor Cyan }
function Show([string]$Label, $Value) { Write-Host ("   {0,-26} {1}" -f $Label, $Value) }

Step "1. Login (admin, owner, customer, partner)"
$admin = Login "9999999999" "Admin" "CUSTOMER"
$owner = Login "9111111111" "Owner One" "RESTAURANT"
$cust  = Login "9222222222" "Customer One" "CUSTOMER"
$rider = Login "9333333333" "Rider One" "PARTNER"
Show "tokens" "ok"

Step "2. Partner goes online near the restaurant"
Api POST "/api/v1/partner/profile" @{ vehicleType = "BIKE"; vehicleNumber = "TS09AB1234" } $rider | Out-Null
Api PATCH "/api/v1/partner/status" @{ status = "ONLINE" } $rider | Out-Null
Api POST "/api/v1/partner/location" @{ lat = 17.4480; lng = 78.3910 } $rider | Out-Null
Show "partner" "ONLINE"

Step "3. Restaurant: create, admin approves, add menu"
$rest = Api POST "/api/v1/owner/restaurants" @{ name = "E2E Biryani House"; cuisine = "Biryani"; addressLine = "Madhapur"; city = "Hyderabad"; pincode = "500081"; lat = 17.4474; lng = 78.3915; openTime = "00:00"; closeTime = "00:00"; minOrderAmount = 100 } $owner
$rid = $rest.id
Api POST "/api/v1/admin/restaurants/$rid/approve" $null $admin | Out-Null
$cat  = Api POST "/api/v1/owner/restaurants/$rid/categories" @{ name = "Biryani"; sortOrder = 1 } $owner
$item = Api POST "/api/v1/owner/restaurants/$rid/items" @{ categoryId = $cat.id; name = "Chicken Dum Biryani"; price = 280; veg = $false } $owner
Show "restaurant id" $rid
Show "item id" $item.id

Step "4. Customer: address, cart, quote"
$addr = Api POST "/api/v1/users/me/addresses" @{ label = "Home"; line1 = "Plot 12, Madhapur"; city = "Hyderabad"; pincode = "500081"; lat = 17.4500; lng = 78.3900; isDefault = $true } $cust
Api PUT "/api/v1/cart/items?replace=true" @{ itemId = $item.id; quantity = 2 } $cust | Out-Null
$quote = Api GET "/api/v1/cart/quote?addressId=$($addr.id)&couponCode=FLAT30" $null $cust
Show "subtotal" $quote.subtotal
Show "discount (FLAT30)" $quote.discount
Show "tax" $quote.tax
Show "delivery fee" $quote.deliveryFee
Show "total" $quote.total

Step "5. Place COD order (idempotent)"
$key = [guid]::NewGuid().ToString()
$order = Api POST "/api/v1/orders" @{ addressId = $addr.id; couponCode = "FLAT30"; paymentMethod = "COD" } $cust @{ "Idempotency-Key" = $key }
$again = Api POST "/api/v1/orders" @{ addressId = $addr.id; couponCode = "FLAT30"; paymentMethod = "COD" } $cust @{ "Idempotency-Key" = $key }
$oid = $order.id
Show "order id" $oid
Show "status" $order.status
Show "same order on retry?" ($again.id -eq $oid)

Step "6. Restaurant accepts -> dispatch finds the partner"
Api POST "/api/v1/owner/orders/$oid/accept" $null $owner | Out-Null
Start-Sleep -Seconds 3
$offer = Api GET "/api/v1/partner/offers/current" $null $rider
if (-not $offer) { throw "No delivery offer reached the partner (is Redis running and the partner online?)" }
Show "offer for order" $offer.orderId
Show "payout" $offer.payout
Api POST "/api/v1/partner/offers/$oid/accept" $null $rider | Out-Null
Show "partner" "accepted"

Step "7. Prepare, ready, pickup, track, deliver"
Api POST "/api/v1/owner/orders/$oid/preparing" $null $owner | Out-Null
Api POST "/api/v1/owner/orders/$oid/ready" $null $owner | Out-Null
Api POST "/api/v1/partner/deliveries/$oid/pickup" $null $rider | Out-Null
Api POST "/api/v1/partner/location" @{ lat = 17.4490; lng = 78.3905 } $rider | Out-Null
$track = Api GET "/api/v1/orders/$oid/tracking" $null $cust
Show "tracking status" $track.orderStatus
Show "partner" $track.partner.name
Show "ETA (min)" $track.etaMinutes
Api POST "/api/v1/partner/deliveries/$oid/deliver" $null $rider | Out-Null

Step "8. Review + final state"
Api POST "/api/v1/orders/$oid/review" @{ restaurantRating = 5; deliveryRating = 4; comment = "Great biryani!" } $cust | Out-Null
$final = Api GET "/api/v1/orders/$oid" $null $cust
Show "final status" $final.status
Show "history steps" $final.history.Count
Show "unread notifications" (Api GET "/api/v1/notifications/unread-count" $null $cust).unread
Show "partner earnings today" (Api GET "/api/v1/partner/earnings" $null $rider).today

Step "9. Online payment (mock) + cancel/refund"
Api PUT "/api/v1/cart/items?replace=true" @{ itemId = $item.id; quantity = 1 } $cust | Out-Null
$o2 = Api POST "/api/v1/orders" @{ addressId = $addr.id; paymentMethod = "ONLINE" } $cust
Show "after place" $o2.status
$paid = Api POST "/api/v1/payments/mock/$($o2.id)/confirm?success=true" $null $cust
Show "after payment" $paid.status
$cancelled = Api POST "/api/v1/orders/$($o2.id)/cancel" $null $cust
Show "after cancel" $cancelled.status
Show "payment status" $cancelled.payment.status

Step "10. Admin stats"
$stats = Api GET "/api/v1/admin/stats" $null $admin
Show "orders today" $stats.ordersToday
Show "delivered revenue" $stats.deliveredRevenue

Write-Host ""
Write-Host "ALL STEPS PASSED" -ForegroundColor Green
