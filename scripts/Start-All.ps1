# Run from PowerShell: powershell -ExecutionPolicy Bypass -File .\scripts\Start-All.ps1
# Database must already exist. No password is written to disk.
$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $PSScriptRoot
$env:DB_USER = Read-Host 'MySQL user (root)'
if ([string]::IsNullOrWhiteSpace($env:DB_USER)) { $env:DB_USER = 'root' }
$secure = Read-Host 'MySQL password' -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $env:DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
$bytes = New-Object byte[] 32
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes); $rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$env:AUTH_REQUIRED = 'true'
$mvn = Get-Command mvn -ErrorAction SilentlyContinue
foreach ($service in @('hello-spring-boot','BTH3-Product-Service','BTH4-Order-Service','BTH5-Report-Service','BTH6-Sales-Workflow-Service')) {
  $path = Join-Path $root $service
  $wrapper = Join-Path $root 'mvnw.cmd'
  $pom = Join-Path $path 'pom.xml'
  $pom = $pom.Replace("'","''")
  $cmd = if ($mvn) { "mvn -f '$pom' spring-boot:run" } else { "& '$($wrapper.Replace("'","''"))' -f '$pom' spring-boot:run" }
  Start-Process powershell -ArgumentList @('-NoExit','-Command',"$([char]34)$cmd$([char]34)") -WorkingDirectory $root
}
Remove-Item Env:DB_PASSWORD -ErrorAction SilentlyContinue
Remove-Item Env:JWT_SECRET -ErrorAction SilentlyContinue
Write-Host 'Wait for each Tomcat to start. Open http://localhost:8086'
