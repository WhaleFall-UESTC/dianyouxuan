local voucherId = ARGV[1]
local userId = ARGV[2]
local orderId = ARGV[3]

local stockKey = 'seckill:stock:' .. voucherId
local orderKey = 'seckill:order:' .. voucherId

-- 判断库存充足？
if (tonumber(redis.call('get', stockKey)) <= 0) then
    return 1
end

-- 用户是否已经购买？
if (redis.call('sismember', orderKey, userId) == 1) then
    return 2
end

-- 扣除库存
redis.call('incrby', stockKey, -1)

-- 将 userId 加入已购买集合
redis.call('sadd', orderKey, userId)

-- 判断有资格，发送消息到 Redis 阻塞队列
redis.call('xadd', 'stream.orders', '*', 'userId', userId, 'voucherId', voucherId, 'id', orderId)

return 0