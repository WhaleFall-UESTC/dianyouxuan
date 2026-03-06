package cn.uestc.dianyouxuan.controller;

import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.service.ICampusPostService;
import cn.uestc.dianyouxuan.service.ICampusServiceAppService;
import cn.uestc.dianyouxuan.service.IUserService;
import cn.uestc.dianyouxuan.service.IActivityOrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/campus-admin")
public class CampusOpsDashboardController {

    @Resource
    private IUserService userService;
    @Resource
    private ICampusServiceAppService campusServiceAppService;
    @Resource
    private ICampusPostService campusPostService;
    @Resource
    private IActivityOrderService activityOrderService;

    @GetMapping("/overview")
    public Result overview() {
        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        Map<String, Object> metrics = new HashMap<>();
        metrics.put("totalUsers", userService.count());
        metrics.put("totalCampusServices", campusServiceAppService.count());
        metrics.put("totalPosts", campusPostService.count());
        metrics.put("todayActivityOrders", activityOrderService.query().ge("create_time", todayStart).count());
        return Result.ok(metrics);
    }
}






