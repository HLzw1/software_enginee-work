$ErrorActionPreference = 'Stop'
try {
  $r = Invoke-WebRequest -Uri 'http://127.0.0.1:9090/user?pageNum=1&pageSize=10' -Method GET
  Write-Output $r.Content
} catch {
  $resp = $_.Exception.Response
  if ($resp -ne $null) {
    $sr = New-Object System.IO.StreamReader($resp.GetResponseStream())
    $content = $sr.ReadToEnd()
    Write-Output "Error response body:"
    Write-Output $content
  } else {
    Write-Output 'No response from server'
  }
}
