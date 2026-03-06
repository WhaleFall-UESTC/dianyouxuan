package cn.uestc.dianyouxuan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.ActivityOrder;

/**
 * <p>
 *  鏈嶅姟绫?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
public interface IActivityOrderService extends IService<ActivityOrder> {

    Result placeFlashOrder(Long activityId);

    void createActivityOrder(ActivityOrder activityOrder);
}






