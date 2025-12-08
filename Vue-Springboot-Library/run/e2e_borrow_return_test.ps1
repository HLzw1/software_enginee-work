$baseUrl = 'http://127.0.0.1:9090'
Write-Host "Base URL: $baseUrl"

# 获取第一个读者
$userResp = Invoke-RestMethod -Uri "$baseUrl/user?pageNum=1&pageSize=10" -Method GET
if ($userResp.code -ne 0) { Write-Error "获取用户失败: $($userResp.msg)"; exit 1 }
$user = $userResp.data.records[0]
Write-Host "Selected user:`n$(ConvertTo-Json $user -Depth 3)" -ForegroundColor Cyan

# 获取第一本书
$bookResp = Invoke-RestMethod -Uri "$baseUrl/book?pageNum=1&pageSize=10" -Method GET
if ($bookResp.code -ne 0) { Write-Error "获取图书失败: $($bookResp.msg)"; exit 1 }
$book = $bookResp.data.records[0]
Write-Host "Selected book before changes:`n$(ConvertTo-Json $book -Depth 3)" -ForegroundColor Cyan

# 将库存设置为 1
$setStock = @{ id = $book.id; stock = 1 }
$setStockJson = $setStock | ConvertTo-Json -Depth 3
Write-Host "Setting book stock to 1..."
$resp = Invoke-RestMethod -Uri "$baseUrl/book" -Method Put -Body $setStockJson -ContentType 'application/json'
Write-Host "Set stock response: $(ConvertTo-Json $resp)" -ForegroundColor Green

# 确认书的信息
$bookResp2 = Invoke-RestMethod -Uri "$baseUrl/book?pageNum=1&pageSize=10" -Method GET
$book2 = $bookResp2.data.records | Where-Object { $_.isbn -eq $book.isbn } | Select-Object -First 1
Write-Host "Book after stock set:`n$(ConvertTo-Json $book2 -Depth 3)" -ForegroundColor Cyan

# 执行借阅
$borrownum = ($book2.borrownum -as [int])
if (-not $borrownum) { $borrownum = 0 }
$payload = @{ isbn = $book2.isbn; bookname = $book2.name; readerId = $user.id; borrownum = $borrownum + 1 }
$payloadJson = $payload | ConvertTo-Json -Depth 4
Write-Host "Borrow payload: $payloadJson"
$borrowResp = Invoke-RestMethod -Uri "$baseUrl/book/borrow" -Method Post -Body $payloadJson -ContentType 'application/json'
Write-Host "Borrow response: $(ConvertTo-Json $borrowResp)" -ForegroundColor Green

# 查看书库存是否减少
$bookResp3 = Invoke-RestMethod -Uri "$baseUrl/book?pageNum=1&pageSize=50" -Method GET
$bookAfterBorrow = $bookResp3.data.records | Where-Object { $_.isbn -eq $book2.isbn } | Select-Object -First 1
Write-Host "Book after borrow:`n$(ConvertTo-Json $bookAfterBorrow -Depth 3)" -ForegroundColor Cyan

# 模拟还书：更新 book 状态=1（后端会增加库存），并更新 lend record
Write-Host "Returning book: updating book status=1 to increment stock"
$updateReturn = @{ id = $book2.id; status = '1' }
$updateReturnJson = $updateReturn | ConvertTo-Json
$returnResp = Invoke-RestMethod -Uri "$baseUrl/book" -Method Put -Body $updateReturnJson -ContentType 'application/json'
Write-Host "Return book (update) response: $(ConvertTo-Json $returnResp)" -ForegroundColor Green

# 更新 LendRecord1: set returnTime and status
$now = (Get-Date).ToString('yyyy-MM-dd HH:mm:ss')
$lendUpdate = @{ isbn = $book2.isbn; readerId = $user.id; borrownum = $payload.borrownum; returnTime = $now; status = '1' }
$lendUpdateJson = $lendUpdate | ConvertTo-Json -Depth 4
Write-Host "Updating lend record: $lendUpdateJson"
$lendResp = Invoke-RestMethod -Uri "$baseUrl/LendRecord1/" -Method Put -Body $lendUpdateJson -ContentType 'application/json'
Write-Host "LendRecord1 update response: $(ConvertTo-Json $lendResp)" -ForegroundColor Green

# 删除 bookwithuser 记录（触发逾期检测逻辑）
$delBody = @{ isbn = $book2.isbn; id = $user.id; bookName = $book2.name; nickName = $user.username; lendtime = $now; deadtime = $now; prolong = 1 }
$delJson = $delBody | ConvertTo-Json -Depth 5
Write-Host "Calling bookwithuser/deleteRecord: $delJson"
$delResp = Invoke-RestMethod -Uri "$baseUrl/bookwithuser/deleteRecord" -Method Post -Body $delJson -ContentType 'application/json'
Write-Host "bookwithuser delete response: $(ConvertTo-Json $delResp)" -ForegroundColor Green

# 最终检查：书库存、用户 overdueCount 与 blacklisted
$finalBookResp = Invoke-RestMethod -Uri "$baseUrl/book?pageNum=1&pageSize=50" -Method GET
$finalBook = $finalBookResp.data.records | Where-Object { $_.isbn -eq $book2.isbn } | Select-Object -First 1
Write-Host "Final book state:`n$(ConvertTo-Json $finalBook -Depth 3)" -ForegroundColor Cyan

$finalUserResp = Invoke-RestMethod -Uri "$baseUrl/user/usersearch?pageNum=1&pageSize=50&search1=$($user.id)" -Method GET
$finalUser = $finalUserResp.data.records | Where-Object { $_.id -eq $user.id } | Select-Object -First 1
Write-Host "Final user state:`n$(ConvertTo-Json $finalUser -Depth 3)" -ForegroundColor Cyan

Write-Host "E2E test completed." -ForegroundColor Yellow
