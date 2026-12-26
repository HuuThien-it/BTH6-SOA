$ErrorActionPreference='Stop'
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
$demo = @(
  @{name="Laptop Dell BTH6 $stamp"; description='Demo';price=18500000;quantity=10;cost=14000000},
  @{name="Chuot Bluetooth BTH6 $stamp";description='Demo';price=350000;quantity=20;cost=200000}
)
foreach($item in $demo) {
  $p = Invoke-RestMethod 'http://localhost:8081/products' -Method Post -ContentType 'application/json' -Body (@{name=$item.name;description=$item.description;price=$item.price;quantity=$item.quantity}|ConvertTo-Json)
  Invoke-RestMethod "http://localhost:8083/costs/$($p.id)" -Method Put -ContentType 'application/json' -Body (@{unitCost=$item.cost}|ConvertTo-Json) | Out-Null
  Write-Host "Product ID $($p.id): $($p.name)"
}
