package cn.uestc.dianyouxuan.controller;


import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.service.ISocialFollowService;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 *  鍓嶇鎺у埗鍣?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/social")
public class SocialGraphController {

    @Resource
    private ISocialFollowService socialFollowService;

    @PutMapping("/{id}/{isFollow}")
    public Result follow(@PathVariable final Long id, @PathVariable final Boolean isFollow) {
        return socialFollowService.follow(id, isFollow);
    }

    @GetMapping("/or/not/{id}")
    public Result followOrNot(@PathVariable final Long id) {
        return socialFollowService.isFollow(id);
    }

    @GetMapping("/common/{id}")
    public Result common(@PathVariable final Long id) {
        return socialFollowService.commonFollow(id);
    }
}







