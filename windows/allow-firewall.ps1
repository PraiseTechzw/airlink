# Run as Administrator: opens the local-network ports AirLink needs.
$ErrorActionPreference = "Stop"

$principal = New-Object Security.Principal.WindowsPrincipal([Security.Principal.WindowsIdentity]::GetCurrent())
if (-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)) {
  throw "Run this script from an elevated PowerShell (Run as Administrator)."
}

$rules = @(
  @{ Name = "AirLink Discovery (UDP 47589)"; Protocol = "UDP"; Port = 47589 },
  @{ Name = "AirLink Transfer (TCP 47590)"; Protocol = "TCP"; Port = 47590 }
)

foreach ($rule in $rules) {
  if (-not (Get-NetFirewallRule -DisplayName $rule.Name -ErrorAction SilentlyContinue)) {
    New-NetFirewallRule `
      -DisplayName $rule.Name `
      -Direction Inbound `
      -Action Allow `
      -Profile Private `
      -Protocol $rule.Protocol `
      -LocalPort $rule.Port | Out-Null
    Write-Host "Added: $($rule.Name)"
  } else {
    Write-Host "Already present: $($rule.Name)"
  }
}

Write-Host "AirLink firewall ports are open for private networks."
