# Stops the XAMPP servers cleanly. Data is kept.
param([string]$Xampp = 'C:\xampp')
& "$Xampp\mysql\bin\mysqladmin.exe" -u root shutdown
Get-Process httpd -ErrorAction SilentlyContinue | Where-Object { $_.Path -like "$Xampp\*" } | Stop-Process -Force
'GATHER server stopped.'
