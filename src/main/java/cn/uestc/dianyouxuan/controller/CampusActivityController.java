package cn.uestc.dianyouxuan.controller;


import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.CampusActivity;
import cn.uestc.dianyouxuan.service.ICampusActivityService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 *  前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/activity")
public class CampusActivityController {

    @Resource
    private ICampusActivityService campusActivityService;

    /**
     * 新增普券
     * @param activity 优惠券信息
     * @return 优惠券id
     */
    @PostMapping
    public Result addActivity(@RequestBody CampusActivity activity) {
        campusActivityService.save(activity);
        return Result.ok(activity.getId());
    }

    /**
     * 新增秒杀券
     * @param activity 优惠券信息，包含秒杀信息
     * @return 优惠券id
     */
    @PostMapping("/flash")
    public Result addFlashActivity(@RequestBody CampusActivity activity) {
        campusActivityService.addFlashActivity(activity);
        return Result.ok(activity.getId());
    }

    /**
     * 查询店铺的优惠券列表
     * @param campusServiceId 店铺id
     * @return 优惠券列表
     */
    @GetMapping("/list/{campusServiceId}")
    public Result queryActivitiesByCampusService(@PathVariable("campusServiceId") Long campusServiceId) {
       return campusActivityService.queryActivitiesByCampusService(campusServiceId);
    }
}








