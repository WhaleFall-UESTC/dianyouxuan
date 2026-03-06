local activityId = ARGV[1]
local userId = ARGV[2]
local orderId = ARGV[3]

local stockKey = 'activity:stock:' .. activityId
local orderKey = 'activity:order:' .. activityId

-- 判断库存是否充足
if (tonumber(redis.call('get', stockKey)) <= 0) then
    return 1
end

-- 判断用户是否已经购买
if (redis.call('sismember', orderKey, userId) == 1) then
    return 2
end

-- 扣除库存
redis.call('incrby', stockKey, -1)

-- 将 userId 加入已购买集合
redis.call('sadd', orderKey, userId)

-- 判断有资格，发消息到 Redis 阻塞队列
redis.call('xadd', 'stream.campus.orders', '*', 'userId', userId, 'activityId', activityId, 'id', orderId)

return 0

