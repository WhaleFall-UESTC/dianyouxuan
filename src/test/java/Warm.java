import cn.uestc.dianyouxuan.entity.CampusService;
import cn.uestc.dianyouxuan.mapper.CampusServiceMapper;
import cn.uestc.dianyouxuan.service.ICampusServiceAppService;
import cn.uestc.dianyouxuan.utils.CachaClient;
import cn.uestc.dianyouxuan.utils.RedisIdWorker;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import javax.annotation.Resource;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static cn.uestc.dianyouxuan.utils.RedisConstants.CACHE_CAMPUS_SERVICE_KEY;

@SpringBootTest(classes = cn.uestc.dianyouxuan.DianYouXuanCampusApplication.class)
public class Warm {

    @Resource
    private CachaClient cachaClient;
    @Resource
    private ICampusServiceAppService campusServiceAppService;

    @Resource
    private RedisIdWorker redisIdWorker;

    private ExecutorService executorService = Executors.newFixedThreadPool(500);

    @Test
    public void warm() {
        CampusService shop = campusServiceAppService.getById(1);
        if (shop != null) {
            cachaClient.setWithLogicalExpire(CACHE_CAMPUS_SERVICE_KEY + 1L, shop, 10L, TimeUnit.SECONDS);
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






