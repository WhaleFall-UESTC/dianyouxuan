package cn.uestc.dianyouxuan.controller;


import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.service.IActivityOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * <p>
 *  鍓嶇鎺у埗鍣?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/activity-order")
public class CampusActivityOrderController {

    @Autowired
    private IActivityOrderService activityOrderService;

    @PostMapping("/flash/{id}")
    public Result placeFlashOrder(@PathVariable("id") Long activityId) {
        return activityOrderService.placeFlashOrder(activityId);
    }
}








