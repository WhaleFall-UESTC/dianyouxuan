package cn.uestc.dianyouxuan.utils;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

@Component
public class RedisIdWorker {

    private static final long BEGIN_TIMESTAMP = 1640995200L;

    private static final int COUNT_BITS = 32;

    private final StringRedisTemplate stringRedisTemplate;

    public RedisIdWorker(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    public long nextId(String keyPrefix) {
        LocalDateTime now = LocalDateTime.now();
        long second = now.toEpochSecond(ZoneOffset.UTC);
        long timestamp = second - BEGIN_TIMESTAMP;

        // 生成序列号，组成：31 位时间戳 + 32 位订单序列号
        // 订单序列号为“当天的第几个订单”，Redis 中以日期为 key 来存储
        String key = "icr:" + keyPrefix + ":" + now.format(DateTimeFormatter.ofPattern("yyyy:MM:dd"));
        long count = stringRedisTemplate.opsForValue().increment(key);

        return ((timestamp << COUNT_BITS) | count);
    }

//    public static void main(String[] args) {
//        LocalDateTime time = LocalDateTime.of (2022, 1, 1, 0, 0, 0);
//        Long second = time.toEpochSecond(ZoneOffset.UTC);
//        System.out.println(second);
//    }
}






