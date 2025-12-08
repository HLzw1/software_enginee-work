$ErrorActionPreference = 'Stop'
Write-Output "1) 获取书籍列表..."
$books = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book?pageNum=1&pageSize=100' -Method GET
$allBooks = $books.data.records
$book = $allBooks | Where-Object { $_.status -ne '0' } | Select-Object -First 1
if (-not $book) { $book = $allBooks[0] }
Write-Output ("选中图书: id=$($book.id), isbn=$($book.isbn), name=$($book.name), status=$($book.status), stock=$($book.stock)")

Write-Output "2) 把该书库存设置为 1（如果已存在 stock 则覆盖）..."
$body = @{ id = $book.id; stock = 1 } | ConvertTo-Json
$resPut = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book' -Method PUT -Body $body -ContentType 'application/json'
Write-Output ("PUT /book 响应: " + (ConvertTo-Json $resPut))

Write-Output "3) 选择一个读者用户..."
$users = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/user?pageNum=1&pageSize=100' -Method GET
$user = $users.data.records | Select-Object -First 1
Write-Output ("选中用户: id=$($user.id), username=$($user.username), blacklisted=$($user.blacklisted)")

if ($user.blacklisted -eq 1) {
    Write-Output '用户在黑名单，解除黑名单以便测试'
    $u = @{ id = $user.id; blacklisted = 0 } | ConvertTo-Json
    Invoke-RestMethod -Uri 'http://127.0.0.1:9090/user' -Method PUT -Body $u -ContentType 'application/json'
}

Write-Output "4) 发起借书请求 POST /book/borrow ..."
$payload = @{ isbn = $book.isbn; bookname = $book.name; readerId = $user.id; borrownum = 1 } | ConvertTo-Json
$borrowRes = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book/borrow' -Method POST -Body $payload -ContentType 'application/json'
Write-Output ("借书响应: " + (ConvertTo-Json $borrowRes))

Write-Output "5) 查询该书最新状态（库存/状态）..."
$bookAfter = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book?pageNum=1&pageSize=100' -Method GET
$selected = $bookAfter.data.records | Where-Object { $_.id -eq $book.id }
Write-Output ("书籍现状: " + (ConvertTo-Json $selected))

Write-Output "6) 模拟归还：先 PUT /book 设置 status=1（后端会增加库存）"
$putReturn = @{ id = $book.id; status = '1' } | ConvertTo-Json
$r1 = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/book' -Method PUT -Body $putReturn -ContentType 'application/json'
Write-Output ("PUT /book (还书) 响应: " + (ConvertTo-Json $r1))

Write-Output "7) 更新 LendRecord（PUT /LendRecord1/）以设置 returnTime 和 status=1"
$lr = @{ isbn = $book.isbn; readerId = $user.id; borrownum = 1; returnTime = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss'); status = '1' } | ConvertTo-Json
$r2 = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/LendRecord1' -Method PUT -Body $lr -ContentType 'application/json'
Write-Output ("PUT /LendRecord1 响应: " + (ConvertTo-Json $r2))

Write-Output "8) 删除 bookwithuser 记录触发归还逻辑 /bookwithuser/deleteRecord"
$bwu = @{ isbn = $book.isbn; id = $user.id } | ConvertTo-Json
$r3 = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/bookwithuser/deleteRecord' -Method POST -Body $bwu -ContentType 'application/json'
Write-Output ("POST /bookwithuser/deleteRecord 响应: " + (ConvertTo-Json $r3))

Write-Output "9) 最后查询用户的 overdueCount 与 blacklisted 状态..."
$usrAfter = Invoke-RestMethod -Uri 'http://127.0.0.1:9090/user?pageNum=1&pageSize=100' -Method GET
$me = $usrAfter.data.records | Where-Object { $_.id -eq $user.id }
Write-Output ("用户现状: " + (ConvertTo-Json $me))

Write-Output '测试完成.'
