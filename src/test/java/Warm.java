import com.hmdp.entity.Shop;
import com.hmdp.mapper.ShopMapper;
import com.hmdp.service.IShopService;
import com.hmdp.utils.CachaClient;
import com.hmdp.utils.RedisIdWorker;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static com.hmdp.utils.RedisConstants.CACHE_SHOP_KEY;

@SpringBootTest(classes = com.hmdp.HmDianPingApplication.class)
public class Warm {

    @Resource
    private CachaClient cachaClient;
    @Resource
    private IShopService shopService;

    @Resource
    private RedisIdWorker redisIdWorker;

    private ExecutorService executorService = Executors.newFixedThreadPool(500);

    @Test
    public void warm() {
        Shop shop = shopService.getById(1);
        if (shop != null) {
            cachaClient.setWithLogicalExpire(CACHE_SHOP_KEY + 1L, shop, 10L, TimeUnit.SECONDS);
        }
    }

    @Test
    public void warmRedisId() throws InterruptedException {
        CountDownLatch countDownLatch = new CountDownLatch(300);
        Runnable task = () -> {
           for (int i = 0; i < 100; i++) {
               long id = redisIdWorker.nextId("order");
               System.out.println("id = " + id);
           }
           countDownLatch.countDown();
       };

       long begin = System.currentTimeMillis();
       for (int i = 0; i < 300; i++) {
           executorService.submit(task);
       }
       countDownLatch.await();
       long end = System.currentTimeMillis();
       System.out.println(end - begin);
    }

}
