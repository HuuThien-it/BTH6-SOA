# Mutates real LOCAL demo data. Creates a fresh product and checkout per run.
$ErrorActionPreference='Stop'
$stamp=[Guid]::NewGuid().ToString('N')
function Check($condition,$message){if(-not $condition){throw "FAIL: $message"};Write-Host "PASS: $message"}
$login=Invoke-RestMethod 'http://localhost:8080/login' -Method Post -ContentType 'application/json' -Body '{"userName":"student","password":"123456"}'
$headers=@{Authorization="Bearer $($login.token)";'Idempotency-Key'="e2e-$stamp"}
$p=Invoke-RestMethod 'http://localhost:8081/products' -Method Post -ContentType 'application/json' -Body (@{name="E2E $stamp";description="Demo";price=18500000;quantity=10}|ConvertTo-Json)
Invoke-RestMethod "http://localhost:8083/costs/$($p.id)" -Method Put -ContentType 'application/json' -Body '{"unitCost":14000000}' | Out-Null
$body=@{customerName='E2E Customer';customerEmail='test@example.com';items=@(@{productId=$p.id;quantity=2})}|ConvertTo-Json -Depth 5
$r=Invoke-RestMethod 'http://localhost:8086/api/checkouts' -Method Post -Headers $headers -ContentType 'application/json' -Body $body
Check ($r.status -eq 'SUCCEEDED') "Completed checkout and report ($($r.status))"
$q=Invoke-RestMethod "http://localhost:8081/products/$($p.id)"
Check ($q.quantity -eq 8) 'Inventory 10 -> 8'
$o=Invoke-RestMethod "http://localhost:8082/orders/$($r.orderId)"
Check ($o.status -eq 'COMPLETED' -and $o.items[0].quantity -eq 2) 'Order is completed, item quantity=2'
$rr=Invoke-RestMethod "http://localhost:8086/api/reports/orders/$($r.orderId)" -Headers $headers
Check ($rr.revenue -eq 37000000 -and $rr.cost -eq 28000000 -and $rr.profit -eq 9000000) 'Revenue, cost and profit'
$pr=Invoke-RestMethod "http://localhost:8086/api/reports/products/$($p.id)" -Headers $headers
Check ($pr.stockQuantity -eq 8 -and $pr.soldQuantity -eq 2) 'Product report stock/sold'
$again=Invoke-RestMethod 'http://localhost:8086/api/checkouts' -Method Post -Headers $headers -ContentType 'application/json' -Body $body
Check ($again.orderId -eq $r.orderId -and $again.reportId -eq $r.reportId) 'Idempotency'
Check ((Invoke-RestMethod "http://localhost:8081/products/$($p.id)").quantity -eq 8) 'No duplicate inventory decrement'
Write-Host 'All end-to-end checks passed.'
