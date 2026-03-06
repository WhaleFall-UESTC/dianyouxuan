package cn.uestc.dianyouxuan.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.ActivityOrder;
import cn.uestc.dianyouxuan.mapper.ActivityOrderMapper;
import cn.uestc.dianyouxuan.service.IFlashActivityService;
import cn.uestc.dianyouxuan.service.IActivityOrderService;
import cn.uestc.dianyouxuan.utils.RedisIdWorker;
import cn.uestc.dianyouxuan.utils.UserHolder;
import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.aop.framework.AopContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.stream.*;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.PostConstruct;
import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.*;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
@Slf4j
public class ActivityOrderServiceImpl extends ServiceImpl<ActivityOrderMapper, ActivityOrder> implements IActivityOrderService {

    @Resource
    private IFlashActivityService flashActivityService;
    @Resource
    private RedisIdWorker redisIdWorker;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private RedissonClient redissonClient;

    private static final DefaultRedisScript<Long> FLASH_ACTIVITY_SCRIPT;

//    private BlockingQueue<ActivityOrder> orderTasks = new ArrayBlockingQueue<>(1024 * 1024);
    private static final ExecutorService FLASH_ACTIVITY_ORDER_EXECUTOR = Executors.newSingleThreadExecutor();

    private IActivityOrderService proxy;

    static {
        FLASH_ACTIVITY_SCRIPT = new DefaultRedisScript<>();
        FLASH_ACTIVITY_SCRIPT.setLocation(new ClassPathResource("flash-activity.lua"));
        FLASH_ACTIVITY_SCRIPT.setResultType(Long.class);
    }

    private class ActivityOrderHandler implements Runnable {
        String queueName = "stream.campus.orders";

        // 这里但凡有个格式不对就直接死循环

        @Override
        public void run() {
            while (true) {
                try {
                    // 从队列中获取订单任务
                    List<MapRecord<String, Object, Object>> list = stringRedisTemplate.opsForStream().read(
                            Consumer.from("g1", "c1"),
                            StreamReadOptions.empty().count(1).block(Duration.ofSeconds(2)),
                            StreamOffset.create(queueName, ReadOffset.from(">"))
                    );
                    // 判断消息获取是否成功，没有则继续循环获取
                    if (list == null || list.isEmpty()) {
                        continue;
                    }
                    // 获取成功，创建订单，再确认完成
                    MapRecord<String, Object, Object> mapRecord = list.get(0);
                    ActivityOrder activityOrder = BeanUtil.fillBeanWithMap(mapRecord.getValue(), new ActivityOrder(), true);
                    handleActivityOrder(activityOrder);
                    stringRedisTemplate.opsForStream().acknowledge(queueName, "g1", mapRecord.getId());
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                    // 这里是在 ACK 那里失败
                    handlePendingList();
                }
            }
        }

        private void handlePendingList() {
            while (true) {
                try {
                    // 从 pending list 中获取订单任务，不需要 block
                    List<MapRecord<String, Object, Object>> list = stringRedisTemplate.opsForStream().read(
                            Consumer.from("g1", "c1"),
                            StreamReadOptions.empty().count(1),
                            StreamOffset.create(queueName, ReadOffset.from("0"))
                    );
                    // 判断消息获取是否成功，没有则继续循环获取
                    if (list == null || list.isEmpty()) {
                        continue;
                    }
                    // 获取成功，创建订单，再确认完成
                    MapRecord<String, Object, Object> mapRecord = list.get(0);
                    ActivityOrder activityOrder = BeanUtil.fillBeanWithMap(mapRecord.getValue(), new ActivityOrder(), true);
                    handleActivityOrder(activityOrder);
                    stringRedisTemplate.opsForStream().acknowledge(queueName, "g1", mapRecord.getId());
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                    // 还是 ACK 那里失败了，但这里不用归还，本来就是循环处理
                    log.error("处理 pending 订单处理失败");
                    try {
                        Thread.sleep(20);
                    } catch (InterruptedException ex) {
                        throw new RuntimeException(ex);
                    }
                }
            }
        }
    }

    // 在当前类初始化完毕之后执行
    @PostConstruct
    private void init() {
        FLASH_ACTIVITY_ORDER_EXECUTOR.submit(new ActivityOrderHandler());
    }
//
//    @Override
//    public Result placeFlashOrder(Long activityId) {
//        Long userId = UserHolder.getUser().getId();
//        // 执行 lua 判断是否有购买权限
//        Long result = stringRedisTemplate.execute(
//                SECKILL_SCRIPT,
//                Collections.emptyList(),
//                activityId.toString(), userId.toString()
//        );
//
//        int code = result.intValue();
//        if (code == 1) {
//            return Result.fail("库存不足");
//        }
//        if (code == 2) {
//            return Result.fail("已购买");
//        }
//
//        // 如果有，插入阻塞队列，后续处理订单生成
//        long orderId = redisIdWorker.nextId("order");
//        ActivityOrder activityOrder = new ActivityOrder();
//        activityOrder.setId(orderId);
//        activityOrder.setUserId(userId);
//        activityOrder.setVoucherId(activityId);
//        orderTasks.add(activityOrder);
//
//        // 获取代理对象（事务）
//        proxy = (IActivityOrderService) AopContext.currentProxy();
//
//        // 返回订单 ID
//        return Result.ok(orderId);
//    }

    @Override
    public Result placeFlashOrder(Long activityId) {
        Long userId = UserHolder.getUser().getId();
        // 拿到订单 id
        long orderId = redisIdWorker.nextId("order");

        // 执行 lua 判断是否有购买权利，有，推入消息队列
        Long result = stringRedisTemplate.execute(
                FLASH_ACTIVITY_SCRIPT,
                Collections.emptyList(),
                activityId.toString(), userId.toString(), String.valueOf(orderId)
        );

        int code = result.intValue();
        if (code == 1) {
            return Result.fail("库存不足");
        }
        if (code == 2) {
            return Result.fail("Already ordered");
        }

        // 获取代理对象（事务）
        proxy = (IActivityOrderService) AopContext.currentProxy();

        // 返回订单 ID
        return Result.ok(orderId);
    }

//    @Override
//    @Transactional
//    public Result placeFlashOrder(Long activityId) {
//        // 查询优惠券
//        FlashActivity placeFlashOrder = seckillVoucherService.getById(activityId);
//
//        // 秒杀开始
//        if (LocalDateTime.now().isBefore(placeFlashOrder.getBeginTime())) {
//            return Result.fail("秒杀未开始");
//        }
//        // 秒杀结束
//        if (LocalDateTime.now().isAfter(placeFlashOrder.getEndTime())) {
//            return Result.fail("秒杀已结束");
//        }
//
//        // 仍有库存
//        if (placeFlashOrder.getStock() < 1) {
//            return Result.fail("库存不足");
//        }
//
//        Long userId = UserHolder.getUser().getId();
//
////        ILock lock = new SimpleRedisLock("order:" + userId, stringRedisTemplate);
//
//        RLock lock = redissonClient.getLock("lock:order:" + userId);
//
/// /        boolean getLock = lock.tryLock(1200);
//        boolean getLock = lock.tryLock();
//
//        if (!getLock) {
//            // 获取锁失败，返回错误（这个情况下是一个用户并发请求，不必重试）
//            return Result.fail("不允许重复下单");
//        }
//
//        try {
//            // 获取代理对象（事务）
//            IActivityOrderService proxy = (IActivityOrderService) AopContext.currentProxy();
//            return proxy.createActivityOrder(activityId);
//        } finally {
//            lock.unlock();
//        }
//    }

    @Transactional
    public void createActivityOrder(ActivityOrder activityOrder) {
        // 用户已经购买
        Long userId = activityOrder.getUserId();

        // 实现一人一单，相同用户的请求需要尝试获取同一把锁
        int count = query().eq("user_id", userId).eq("voucher_id", activityOrder.getActivityId()).count().intValue();
        if (count > 0) {
            log.error("User already ordered");
            return;
        }

        // 扣库存
        // 若库存不足，不扣减，防止超卖
        boolean success = flashActivityService.update()
                .setSql("stock = stock - 1")
                .eq("voucher_id", activityOrder.getActivityId()).gt("stock", 0)
                .update();

        if (!success) {
            log.error("库存不足");
            return;
        }

        // 保存订单
        activityOrder.setCreateTime(LocalDateTime.now());
        activityOrder.setUpdateTime(LocalDateTime.now());

        save(activityOrder);
    }

    private void handleActivityOrder(ActivityOrder order) {
        // 这里是工作线程，ThreadLocal 里面应当没有 user
        Long userId = order.getUserId();
        RLock lock = redissonClient.getLock("lock:order:" + userId);

        boolean getLock = lock.tryLock();

        if (!getLock) {
            // 获取锁失败
            log.error("Duplicate order is not allowed");
            return;
        }

        try {
            proxy.createActivityOrder(order);
        } finally {
            lock.unlock();
        }
    }
}







