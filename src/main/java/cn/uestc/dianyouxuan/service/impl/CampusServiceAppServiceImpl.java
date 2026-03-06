package cn.uestc.dianyouxuan.service.impl;

import cn.hutool.core.util.BooleanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.CampusService;
import cn.uestc.dianyouxuan.mapper.CampusServiceMapper;
import cn.uestc.dianyouxuan.service.ICampusServiceAppService;
import cn.uestc.dianyouxuan.utils.CachaClient;
import cn.uestc.dianyouxuan.utils.RedisConstants;
import cn.uestc.dianyouxuan.utils.RedisData;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class CampusServiceAppServiceImpl extends ServiceImpl<CampusServiceMapper, CampusService> implements ICampusServiceAppService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Resource
    private CachaClient cachaClient;



    @Override
    public Result queryById(Long id) {
        // 缓存穿透
//        CampusService shop = cachaClient.queryWithPassThrough(RedisConstants.CACHE_CAMPUS_SERVICE_KEY, id, CampusService.class, this::getById, RedisConstants.CACHE_CAMPUS_SERVICE_TTL, TimeUnit.MINUTES);

        // 互斥锁解决缓存击穿
//        CampusService shop = queryWithMutex(id);

        // 逻辑过期解决缓存击穿
        CampusService campusService = cachaClient.queryWithLogicalExpired(
                RedisConstants.CACHE_CAMPUS_SERVICE_KEY, RedisConstants.LOCK_CAMPUS_SERVICE_KEY,
                id, CampusService.class, this::getById, RedisConstants.CACHE_CAMPUS_SERVICE_TTL, TimeUnit.MINUTES
        );

        if (campusService == null) {
            return Result.fail("Campus service not found");
        }
        // 返回
        return Result.ok(campusService);
    }

    @Override
    @Transactional
    public Result update(CampusService campusService) {
        Long id = campusService.getId();
        if (id == null) {
            return Result.fail("Campus service id is required");
        }
        // 先更新数据库，再删除缓存
        updateById(campusService);
        stringRedisTemplate.delete(RedisConstants.CACHE_CAMPUS_SERVICE_KEY + id);

        return Result.ok();
    }

    private CampusService queryWithMutex(Long id) {
        // 1. redis 查缓存
        String key = RedisConstants.CACHE_CAMPUS_SERVICE_KEY + id;
        String campusServiceJson = stringRedisTemplate.opsForValue().get(key);
        if (StrUtil.isNotBlank(campusServiceJson)) {
            return JSONUtil.toBean(campusServiceJson, CampusService.class);
        }
        // 如果得到的是空字符串，说明数据库没有这个数据
        if (campusServiceJson != null) {
            return null;
        }

        // 2. 缓存未命中，查数据库，实现缓存重建
        // 2.1 获取互斥锁
        String lockKey = RedisConstants.LOCK_CAMPUS_SERVICE_KEY + id;
        boolean getLock = tryLock(lockKey);
        CampusService campusService = null;

        try {
            if (!getLock) {
                // 2.2 失败，休眠50ms 并重试获取缓存
                Thread.sleep(50);
                return queryWithMutex(id);
            }

            // 2.3 成功，查数据库，写入缓存，并释放锁
            // 在查数据库之前再次检查缓存（防止等待在锁上的时，已经写回缓存了，做不必要的查询）
            String campusServiceJsonDoubleCheck = stringRedisTemplate.opsForValue().get(key);
            if (StrUtil.isNotBlank(campusServiceJsonDoubleCheck)) {
                return JSONUtil.toBean(campusServiceJsonDoubleCheck, CampusService.class);
            }
            // 如果得到的是空字符串，说明数据库没有这个数据
            if (campusServiceJsonDoubleCheck != null) {
                return null;
            }

            campusService = getById(id);
            // 棢查锁是否可靠
//            Thread.sleep(200);

            if (campusService == null) {
                // 将空值写入redis，应对缓存穿透
                stringRedisTemplate.opsForValue().set(key, "", RedisConstants.CACHE_NULL_TTL, TimeUnit.MINUTES);
                return null;
            }

            // 2.3.1 写入缓存返回
            stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(campusService), RedisConstants.CACHE_CAMPUS_SERVICE_TTL, TimeUnit.MINUTES);

        } catch(InterruptedException e) {
            e.printStackTrace();
        } finally {
            // 2.3.2 放锁
            unlock(lockKey);
        }

        return campusService;
    }

    private boolean tryLock(String key) {
        Boolean flag = stringRedisTemplate.opsForValue().setIfAbsent(key, "1", RedisConstants.LOCK_CAMPUS_SERVICE_TTL, TimeUnit.SECONDS);
        return Boolean.TRUE.equals(flag);
    }

    private void unlock(String key) {
        stringRedisTemplate.delete(key);
    }
}






