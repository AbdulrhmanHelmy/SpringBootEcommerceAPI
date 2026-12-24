param(
    [string]$BaseUrl = 'http://127.0.0.1:8080/api',
    [string]$AdminPassword = $env:ECOMMERCE_SEED_ADMIN_PASSWORD,
    [string]$CustomerPassword = $env:ECOMMERCE_SEED_CUSTOMER_PASSWORD
)
$ErrorActionPreference = 'Stop'
if (([uri]$BaseUrl).Host -notin @('127.0.0.1','localhost')) { throw 'Use a disposable loopback backend' }
if (!$AdminPassword -or !$CustomerPassword) { throw 'Set seeded account passwords' }

function Request([string]$Method, [string]$Path, [hashtable]$Headers = @{}, $Body = $null) {
    $parameters = @{ Uri = "$BaseUrl$Path"; Method = $Method; Headers = $Headers; TimeoutSec = 20 }
    if ($null -ne $Body) {
        $parameters.ContentType = 'application/json'
        $parameters.Body = ($Body | ConvertTo-Json -Depth 8 -Compress)
    }
    Invoke-RestMethod @parameters
}

function Assert-Result([bool]$Condition, [string]$Message) {
    if (!$Condition) { throw $Message }
}

$health = Request GET '/actuator/health/readiness'
Assert-Result ($health.status -eq 'UP') 'Readiness failed'
$admin = (Request POST '/v1/auth/login' @{} @{ email='demo.admin@example.test'; password=$AdminPassword }).data
$customer = (Request POST '/v1/auth/login' @{} @{ email='demo.customer@example.test'; password=$CustomerPassword }).data
$customer = (Request POST '/v1/auth/refresh' @{} @{ token=$customer.refreshToken }).data
$adminHeaders = @{ Authorization="Bearer $($admin.accessToken)" }
$customerHeaders = @{ Authorization="Bearer $($customer.accessToken)" }
$profile = (Request GET '/v1/user' $customerHeaders).data
Assert-Result ($profile.role -eq 'USER') 'Customer profile invalid'
$metrics = Request GET '/actuator/metrics' $adminHeaders
Assert-Result ($metrics.names.Count -gt 0) 'Metrics unavailable'
$product = (Request GET '/v1/product/slug/demo-book').data
Assert-Result ($product.sku -eq 'DEMO-BOOK-001' -and $product.stock -gt 0) 'Seeded product unavailable'
$before = $product.stock
$null = Request POST '/v1/cart/clear' $customerHeaders
$cart = (Request POST "/v1/cart?productId=$($product.id)&quantity=1" $customerHeaders).data
Assert-Result ([decimal]$cart.totals.EGP -eq [decimal]$product.price) 'Cart total differs from product price'
$checkoutHeaders = $customerHeaders.Clone()
$checkoutHeaders['Idempotency-Key'] = "smoke-$([Guid]::NewGuid())"
$checkout = @{ address='Demo delivery address'; phone1='+201111111111' }
$order = (Request POST '/v1/orders/checkout' $checkoutHeaders $checkout).data
$repeat = (Request POST '/v1/orders/checkout' $checkoutHeaders $checkout).data
Assert-Result ($order.id -eq $repeat.id) 'Checkout replay created another order'
$id = $order.id
$null = Request POST "/v1/payment/cod?orderId=$id" $customerHeaders
$null = Request PUT "/v1/orders/admin/$id/status" $adminHeaders @{status='PROCESSING'}
$null = Request PUT "/v1/orders/admin/$id/status" $adminHeaders @{status='SHIPPED';trackingNumber="DEMO-$id"}
$payment = (Request POST "/v1/payment/admin/cod/collect?orderId=$id" $adminHeaders).data
Assert-Result ($payment.status -eq 'PAID') 'COD collection failed'
$delivered = (Request PUT "/v1/orders/admin/$id/status" $adminHeaders @{status='DELIVERED'}).data
Assert-Result ($delivered.orderStatus -eq 'DELIVERED') 'Delivery failed'
$history = (Request GET '/v1/orders?size=100' $customerHeaders).data
Assert-Result (@($history.items | Where-Object { $_.id -eq $id }).Count -eq 1) 'Order missing from customer history'
$today = [DateTime]::UtcNow.ToString('yyyy-MM-dd')
$tomorrow = [DateTime]::UtcNow.AddDays(1).ToString('yyyy-MM-dd')
$report = (Request GET "/v1/admin/reports/commerce?from=$today&to=$tomorrow" $adminHeaders).data
Assert-Result (@($report.payments | Where-Object { $_.method -eq 'CASH_ON_DELIVERY' -and $_.currency -eq 'EGP' }).Count -gt 0) 'Settlement missing from report'
$notification = $null
for ($index=0; $index -lt 15 -and !$notification; $index++) {
    $inbox = (Request GET '/v1/notifications?size=100' $customerHeaders).data
    $notification = $inbox.items | Where-Object { $_.orderId -eq $id -and $_.eventType -eq 'ORDER_DELIVERED' } | Select-Object -First 1
    if (!$notification) { Start-Sleep -Seconds 1 }
}
Assert-Result ($null -ne $notification) 'Scheduled notification not delivered'
$null = Request PUT "/v1/notifications/$($notification.id)/read" $customerHeaders
$returned = (Request PUT "/v1/orders/admin/$id/return?cashRefundConfirmed=true" $adminHeaders).data
Assert-Result ($returned.orderStatus -eq 'RETURNED') 'Return failed'
$reconciled = (Request GET "/v1/product/admin/inventory/$($product.id)/reconcile" $adminHeaders).data
Assert-Result ($reconciled.consistent -and $reconciled.stock -eq $before) 'Restored inventory did not reconcile'
$null = Request POST '/v1/auth/logout' $customerHeaders
$null = Request POST '/v1/auth/logout' $adminHeaders
Write-Output "PASS seeded backend journey: order $id, replay, COD, delivery, notification, refund and stock reconciliation"
