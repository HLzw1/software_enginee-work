$ErrorActionPreference = 'Stop'
Write-Output "1) Get book list..."
$books = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book?pageNum=1&pageSize=100' -Method GET
$allBooks = $books.data.records
$book = $allBooks | Where-Object { $_.status -ne '0' } | Select-Object -First 1
if (-not $book) { $book = $allBooks[0] }
Write-Output ("Selected book: id=$($book.id), isbn=$($book.isbn), name=$($book.name), status=$($book.status), stock=$($book.stock)")

Write-Output "2) Set book stock to 1 (overwrite if exists)..."
$body = @{ id = $book.id; stock = 1 } | ConvertTo-Json
$resPut = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book' -Method PUT -Body $body -ContentType 'application/json'
Write-Output ("PUT /book response: " + (ConvertTo-Json $resPut))

Write-Output "3) Select a reader user..."
$users = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/user?pageNum=1&pageSize=100' -Method GET
$user = $users.data.records | Select-Object -First 1
Write-Output ("Selected user: id=$($user.id), username=$($user.username), blacklisted=$($user.blacklisted)")

if ($user.blacklisted -eq 1) {
    Write-Output 'User is blacklisted, clearing for test'
    $u = @{ id = $user.id; blacklisted = 0 } | ConvertTo-Json
    Invoke-RestMethod -Uri 'http://127.0.0.1:9090/user' -Method PUT -Body $u -ContentType 'application/json'
}

Write-Output "4) POST /book/borrow ..."
$payload = @{ isbn = $book.isbn; bookname = $book.name; readerId = $user.id; borrownum = 1 } | ConvertTo-Json
$borrowRes = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book/borrow' -Method POST -Body $payload -ContentType 'application/json'
Write-Output ("Borrow response: " + (ConvertTo-Json $borrowRes))

Write-Output "5) Query book status after borrow..."
$bookAfter = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book?pageNum=1&pageSize=100' -Method GET
$selected = $bookAfter.data.records | Where-Object { $_.id -eq $book.id }
Write-Output ("Book state: " + (ConvertTo-Json $selected))

Write-Output "6) Simulate return: PUT /book status=1 (server will increase stock)"
$putReturn = @{ id = $book.id; status = '1' } | ConvertTo-Json
$r1 = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book' -Method PUT -Body $putReturn -ContentType 'application/json'
Write-Output ("PUT /book (return) response: " + (ConvertTo-Json $r1))

Write-Output "7) Update LendRecord (PUT /LendRecord1) to set returnTime and status=1"
$lr = @{ isbn = $book.isbn; readerId = $user.id; borrownum = 1; returnTime = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss'); status = '1' } | ConvertTo-Json
$r2 = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/LendRecord1' -Method PUT -Body $lr -ContentType 'application/json'
Write-Output ("PUT /LendRecord1 response: " + (ConvertTo-Json $r2))

Write-Output "8) Delete bookwithuser record to trigger return logic: POST /bookwithuser/deleteRecord"
$bwu = @{ isbn = $book.isbn; id = $user.id } | ConvertTo-Json
$r3 = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/bookwithuser/deleteRecord' -Method POST -Body $bwu -ContentType 'application/json'
Write-Output ("POST /bookwithuser/deleteRecord response: " + (ConvertTo-Json $r3))

Write-Output "9) Finally query user overdueCount and blacklisted state"
$usrAfter = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/user?pageNum=1&pageSize=100' -Method GET
$me = $usrAfter.data.records | Where-Object { $_.id -eq $user.id }
Write-Output ("User state: " + (ConvertTo-Json $me))

Write-Output 'Test complete.'
