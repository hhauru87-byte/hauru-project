$ErrorActionPreference = 'Stop'

# Redis 安装位置和燕雀项目专用配置文件。
$redisServer = 'D:\develop\reids5.0.14\redis-server.exe'
$redisCli = 'D:\develop\reids5.0.14\redis-cli.exe'
$configFile = 'D:\projects\LL_xianxia\redis\yanque-redis.conf'
$dataDirectory = 'D:\projects\LL_xianxia\redis-data'

if (-not (Test-Path -LiteralPath $redisServer)) {
    throw "没有找到 Redis：$redisServer"
}

if (-not (Test-Path -LiteralPath $redisCli)) {
    throw "没有找到 Redis 客户端：$redisCli"
}

# 确保 RDB 和日志目录存在。
New-Item -ItemType Directory -Path $dataDirectory -Force | Out-Null

# Redis 已经运行时，仍要校正持久化目录并验证写入。
# 这样即使 Redis 被误用“裸命令”启动，也不会因 RDB 写入安装目录失败而锁住登录。
$pingResult = & $redisCli -h 127.0.0.1 -p 6379 PING 2>$null
if ($pingResult -eq 'PONG') {
    $redisDataPath = $dataDirectory.Replace('\', '/')
    $setDirectoryResult = & $redisCli -h 127.0.0.1 -p 6379 CONFIG SET dir $redisDataPath
    $setFilenameResult = & $redisCli -h 127.0.0.1 -p 6379 CONFIG SET dbfilename dump.rdb
    $writeTestResult = & $redisCli -h 127.0.0.1 -p 6379 SET 'yanque:health:startup' 'ok' EX 10

    if ($setDirectoryResult -ne 'OK' -or $setFilenameResult -ne 'OK' -or $writeTestResult -ne 'OK') {
        throw 'Redis 已运行，但持久化目录校正或写入测试失败，请检查 Redis 日志。'
    }

    Write-Host 'Redis 已经运行，持久化目录和写入状态均正常。'
    exit 0
}

# 后台启动时必须显式传入项目配置，否则 Redis 会再次写入只读安装目录。
Start-Process -FilePath $redisServer -ArgumentList ('"{0}"' -f $configFile) -WorkingDirectory $dataDirectory -WindowStyle Hidden

# 等待 Redis 完成启动，并立即验证读写能力。
for ($attempt = 1; $attempt -le 20; $attempt++) {
    Start-Sleep -Milliseconds 250
    $pingResult = & $redisCli -h 127.0.0.1 -p 6379 PING 2>$null
    if ($pingResult -eq 'PONG') {
        break
    }
}

if ($pingResult -ne 'PONG') {
    throw 'Redis 启动超时，请检查 redis-data/redis.log。'
}

$writeTestResult = & $redisCli -h 127.0.0.1 -p 6379 SET 'yanque:health:startup' 'ok' EX 10
if ($writeTestResult -ne 'OK') {
    throw 'Redis 已启动，但写入测试失败，请检查 redis-data/redis.log。'
}

Write-Host '燕雀 Redis 已启动且读写正常，数据目录：' $dataDirectory
