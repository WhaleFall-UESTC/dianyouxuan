package cn.uestc.dianyouxuan.controller;


import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.dto.UserDTO;
import cn.uestc.dianyouxuan.entity.CampusPost;
import cn.uestc.dianyouxuan.entity.User;
import cn.uestc.dianyouxuan.service.ICampusPostService;
import cn.uestc.dianyouxuan.service.IUserService;
import cn.uestc.dianyouxuan.utils.SystemConstants;
import cn.uestc.dianyouxuan.utils.UserHolder;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/post")
public class CampusPostController {

    @Resource
    private ICampusPostService campusPostService;
    @Resource
    private IUserService userService;

    @PostMapping
    public Result publishPost(@RequestBody CampusPost post) {
//        // 获取登录用户
//        UserDTO user = UserHolder.getUser();
//        post.setUserId(user.getId());
//        // 保存探店博文
//        campusPostService.save(post);
//        // 返回id
//        return Result.ok(post.getId());

        return campusPostService.publishPost(post);
    }

    @PutMapping("/like/{id}")
    public Result likePost(@PathVariable("id") Long id) {
        // 修改点赞数量
//        campusPostService.update()
//                .setSql("liked = liked + 1").eq("id", id).update();
        return campusPostService.likePost(id);
    }

    @GetMapping("/of/me")
    public Result queryMyPosts(@RequestParam(value = "current", defaultValue = "1") Integer current) {
        // 获取登录用户
        UserDTO user = UserHolder.getUser();
        // 根据用户查询
        Page<CampusPost> page = campusPostService.query()
                .eq("user_id", user.getId()).page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 获取当前页数据
        List<CampusPost> records = page.getRecords();
        return Result.ok(records);
    }

    @GetMapping("/hot")
    public Result queryHotPosts(@RequestParam(value = "current", defaultValue = "1") Integer current) {

        return campusPostService.queryHot(current);
    }

    @GetMapping("/{id}")
    public Result getPost(@PathVariable Long id) {
        return campusPostService.queryById(id);
    }

    @GetMapping("/likes/{id}")
    public Result queryPostLikes(@PathVariable Long id) {
        return campusPostService.queryLikes(id);
    }

    @GetMapping("/of/user")
    public Result queryUserPosts(
            @RequestParam(value = "current", defaultValue = "1") Integer current,
            @RequestParam("id") Long id) {
        Page<CampusPost> page = campusPostService.query().eq("user_id", id)
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        List<CampusPost> records = page.getRecords();
        return Result.ok(records);
    }

    @GetMapping("/of/follow")
    public Result queryPostFeed(@RequestParam("lastId") Long max, @RequestParam(value = "offset", defaultValue = "0") Integer offset) {
        return campusPostService.queryPostFeed(max, offset);
    }
}








