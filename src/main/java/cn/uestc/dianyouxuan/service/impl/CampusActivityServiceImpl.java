package cn.uestc.dianyouxuan.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.uestc.dianyouxuan.config.RedisConfig;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.FlashActivity;
import cn.uestc.dianyouxuan.entity.CampusActivity;
import cn.uestc.dianyouxuan.mapper.CampusActivityMapper;
import cn.uestc.dianyouxuan.service.IFlashActivityService;
import cn.uestc.dianyouxuan.service.ICampusActivityService;
import cn.uestc.dianyouxuan.utils.RedisConstants;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class CampusActivityServiceImpl extends ServiceImpl<CampusActivityMapper, CampusActivity> implements ICampusActivityService {

    @Resource
    private IFlashActivityService flashActivityService;

    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result queryActivitiesByCampusService(Long campusServiceId) {
        // 查询优惠券信息
        List<CampusActivity> activities = getBaseMapper().queryActivitiesByCampusService(campusServiceId);
        // 返回结果
        return Result.ok(activities);
    }

    @Override
    @Transactional
    public void addFlashActivity(CampusActivity activity) {
        // 保存优惠券
        save(activity);
        // 保存秒杀信息
        FlashActivity flashActivity = new FlashActivity();
        flashActivity.setActivityId(activity.getId());
        flashActivity.setStock(activity.getStock());
        flashActivity.setBeginTime(activity.getBeginTime());
        flashActivity.setEndTime(activity.getEndTime());
        flashActivityService.save(flashActivity);

        // 保存到 Redis 当中
        stringRedisTemplate.opsForValue().set(
                RedisConstants.FLASH_ACTIVITY_STOCK_KEY + activity.getId(),
                activity.getStock().toString()
        );
    }
}






