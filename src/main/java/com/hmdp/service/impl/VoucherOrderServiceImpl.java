package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.Result;
import com.hmdp.entity.VoucherOrder;
import com.hmdp.mapper.VoucherOrderMapper;
import com.hmdp.service.ISeckillVoucherService;
import com.hmdp.service.IVoucherOrderService;
import com.hmdp.utils.RedisIdWorker;
import com.hmdp.utils.UserHolder;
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
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder> implements IVoucherOrderService {

    @Resource
    private ISeckillVoucherService seckillVoucherService;
    @Resource
    private RedisIdWorker redisIdWorker;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private RedissonClient redissonClient;

    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;

//    private BlockingQueue<VoucherOrder> orderTasks = new ArrayBlockingQueue<>(1024 * 1024);
    private static final ExecutorService SECKILL_ORDER_EXECUTOR = Executors.newSingleThreadExecutor();

    private IVoucherOrderService proxy;

    static {
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        SECKILL_SCRIPT.setLocation(new ClassPathResource("seckill.lua"));
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    private class VoucherOrderHandler implements Runnable {
        String queueName = "stream.orders";

        // 这里但凡有个格式不对就直接死循环了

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
                    // 判断消息获取是否成功，没有继续循环获取
                    if (list == null || list.isEmpty()) {
                        continue;
                    }
                    // 获取成功，创建订单，再确认完成
                    MapRecord<String, Object, Object> mapRecord = list.get(0);
                    VoucherOrder voucherOrder = BeanUtil.fillBeanWithMap(mapRecord.getValue(), new VoucherOrder(), true);
                    handleVoucherOrder(voucherOrder);
                    stringRedisTemplate.opsForStream().acknowledge(queueName, "g1", mapRecord.getId());
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                    // 这里是在 ACK 那里失败了
                    handlePendingList();
                }
            }
        }

        private void handlePendingList() {
            while (true) {
                try {
                    // 从 pending list 中获取订单任务，但是不需要 Block 了
                    List<MapRecord<String, Object, Object>> list = stringRedisTemplate.opsForStream().read(
                            Consumer.from("g1", "c1"),
                            StreamReadOptions.empty().count(1),
                            StreamOffset.create(queueName, ReadOffset.from("0"))
                    );
                    // 判断消息获取是否成功，没有继续循环获取
                    if (list == null || list.isEmpty()) {
                        continue;
                    }
                    // 获取成功，创建订单，再确认完成
                    MapRecord<String, Object, Object> mapRecord = list.get(0);
                    VoucherOrder voucherOrder = BeanUtil.fillBeanWithMap(mapRecord.getValue(), new VoucherOrder(), true);
                    handleVoucherOrder(voucherOrder);
                    stringRedisTemplate.opsForStream().acknowledge(queueName, "g1", mapRecord.getId());
                } catch (Exception e) {
                    log.error(e.getMessage(), e);
                    // 还是在 ACK 那里失败了。但是这里不用递归，本来就是循环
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
        SECKILL_ORDER_EXECUTOR.submit(new VoucherOrderHandler());
    }
//
//    @Override
//    public Result seckillVoucher(Long voucherId) {
//        Long userId = UserHolder.getUser().getId();
//        // 执行 lua 判断是否有购买权利
//        Long result = stringRedisTemplate.execute(
//                SECKILL_SCRIPT,
//                Collections.emptyList(),
//                voucherId.toString(), userId.toString()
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
//        // 为 0， 有，插入阻塞队列，后续处理订单生成
//        long orderId = redisIdWorker.nextId("order");
//        VoucherOrder voucherOrder = new VoucherOrder();
//        voucherOrder.setId(orderId);
//        voucherOrder.setUserId(userId);
//        voucherOrder.setVoucherId(voucherId);
//        orderTasks.add(voucherOrder);
//
//        // 获取代理对象（事务）
//        proxy = (IVoucherOrderService) AopContext.currentProxy();
//
//        // 返回订单 ID
//        return Result.ok(orderId);
//    }

    @Override
    public Result seckillVoucher(Long voucherId) {
        Long userId = UserHolder.getUser().getId();
        // 拿到订单 id
        long orderId = redisIdWorker.nextId("order");

        // 执行 lua 判断是否有购买权利，有，推入消息队列
        Long result = stringRedisTemplate.execute(
                SECKILL_SCRIPT,
                Collections.emptyList(),
                voucherId.toString(), userId.toString(), String.valueOf(orderId)
        );

        int code = result.intValue();
        if (code == 1) {
            return Result.fail("库存不足");
        }
        if (code == 2) {
            return Result.fail("已购买");
        }

        // 获取代理对象（事务）
        proxy = (IVoucherOrderService) AopContext.currentProxy();

        // 返回订单 ID
        return Result.ok(orderId);
    }

//    @Override
//    @Transactional
//    public Result seckillVoucher(Long voucherId) {
//        // 查询优惠券
//        SeckillVoucher seckillVoucher = seckillVoucherService.getById(voucherId);
//
//        // 秒杀开始？
//        if (LocalDateTime.now().isBefore(seckillVoucher.getBeginTime())) {
//            return Result.fail("秒杀未开始");
//        }
//        // 秒杀结束？
//        if (LocalDateTime.now().isAfter(seckillVoucher.getEndTime())) {
//            return Result.fail("秒杀已结束");
//        }
//
//        // 仍有库存？
//        if (seckillVoucher.getStock() < 1) {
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
//            IVoucherOrderService proxy = (IVoucherOrderService) AopContext.currentProxy();
//            return proxy.createVoucherOrder(voucherId);
//        } finally {
//            lock.unlock();
//        }
//    }

    @Transactional
    public void createVoucherOrder(VoucherOrder voucherOrder) {
        // 用户已经购买？
        Long userId = voucherOrder.getUserId();

        // 实现一人一单，相同用户的请求需要尝试获取同一把锁
        int count = query().eq("user_id", userId).eq("voucher_id", voucherOrder).count().intValue();
        if (count > 0) {
            log.error("用户已购买");
            return;
        }

        // 扣库存
        // 若库存不足 1 不扣，防止超卖
        boolean success = seckillVoucherService.update()
                .setSql("stock = stock - 1")
                .eq("voucher_id", voucherOrder.getVoucherId()).gt("stock", 0)
                .update();

        if (!success) {
            log.error("库存不足");
            return;
        }

        // 保存订单
        voucherOrder.setCreateTime(LocalDateTime.now());
        voucherOrder.setUpdateTime(LocalDateTime.now());

        save(voucherOrder);
    }

    private void handleVoucherOrder(VoucherOrder order) {
        // 这里是工作线程，ThreadLocal 里面应当没有 user
        Long userId = order.getUserId();
        RLock lock = redissonClient.getLock("lock:order:" + userId);

        boolean getLock = lock.tryLock();

        if (!getLock) {
            // 获取锁失败
            log.error("不允许重复下单");
            return;
        }

        try {
            proxy.createVoucherOrder(order);
        } finally {
            lock.unlock();
        }
    }
}
