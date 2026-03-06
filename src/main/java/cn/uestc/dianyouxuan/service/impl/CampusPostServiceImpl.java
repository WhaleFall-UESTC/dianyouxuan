package cn.uestc.dianyouxuan.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.convert.Convert;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.dto.ScrollResult;
import cn.uestc.dianyouxuan.dto.UserDTO;
import cn.uestc.dianyouxuan.entity.CampusPost;
import cn.uestc.dianyouxuan.entity.SocialFollow;
import cn.uestc.dianyouxuan.entity.User;
import cn.uestc.dianyouxuan.mapper.CampusPostMapper;
import cn.uestc.dianyouxuan.service.ICampusPostService;
import cn.uestc.dianyouxuan.service.ISocialFollowService;
import cn.uestc.dianyouxuan.service.IUserService;
import cn.uestc.dianyouxuan.utils.RedisConstants;
import cn.uestc.dianyouxuan.utils.SystemConstants;
import cn.uestc.dianyouxuan.utils.UserHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class CampusPostServiceImpl extends ServiceImpl<CampusPostMapper, CampusPost> implements ICampusPostService {

    @Resource
    private IUserService userService;
    @Resource
    private ISocialFollowService socialFollowService;
    @Resource
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public Result queryById(Long id) {
        CampusPost post = getById(id);
        if (post == null) {
            return Result.fail("Post not found");
        }
        queryPostAuthor(post);
        // 3. 查询 post 是否被点赞
        isPostLiked(post);
        return Result.ok(post);
    }

    private void isPostLiked(CampusPost post) {
        UserDTO userDTO = UserHolder.getUser();
        if (userDTO == null) {
            // 用户未登录，无需查询
            return;
        }
        Long userId = userDTO.getId();
        String key = RedisConstants.CAMPUS_POST_LIKED_KEY + post.getId();
        Double score = stringRedisTemplate.opsForZSet().score(key, userId.toString());
        post.setIsLike(score != null);
    }

    @Override
    public Result likePost(Long id) {
        // 1. 获取登录用户
        Long userId = UserHolder.getUser().getId();
        // 2. 判断当前用户是否已点赞
        String key = RedisConstants.CAMPUS_POST_LIKED_KEY + id;
        Double score = stringRedisTemplate.opsForZSet().score(key, userId.toString());

        if (score == null) {
            // 3. 如果没点，可以点赞，数据库点赞数+1，保存用户到 set
            boolean isSuccess = update().setSql("liked = liked + 1").eq("id", id).update();
            if (isSuccess) {
                stringRedisTemplate.opsForZSet().add(key, userId.toString(), System.currentTimeMillis());
            }
        } else {
            // 4. 已点赞则取消
            boolean isSuccess = update().setSql("liked = liked - 1").eq("id", id).update();
            if (isSuccess) {
                stringRedisTemplate.opsForZSet().remove(key, userId.toString());
            }
        }
        return Result.ok();
    }

    @Override
    public Result queryHot(Integer current) {
        // 根据用户查询
        Page<CampusPost> page = query()
                .orderByDesc("liked")
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 获取当前页数据
        List<CampusPost> records = page.getRecords();
        // 查询用户
        records.forEach(post ->{
            this.queryPostAuthor(post);
            this.isPostLiked(post);
        });
        return Result.ok(records);
    }

    @Override
    public Result queryLikes(Long id) {
        Set<String> top5UserId = stringRedisTemplate.opsForZSet().range(RedisConstants.CAMPUS_POST_LIKED_KEY + id, 0, 4);

        if (top5UserId == null || top5UserId.isEmpty()) {
            return Result.ok();
        }

        List<Long> ids = top5UserId.stream().map(Long::valueOf).collect(Collectors.toList());
        List<UserDTO> users = userService.query().in("id", ids).last("order by field(id," + StrUtil.join(",", ids) + ")").list()
                .stream()
                .map(user -> BeanUtil.copyProperties(user, UserDTO.class))
                .collect(Collectors.toList());

        return Result.ok(users);
    }

    @Override
    public Result publishPost(CampusPost post) {
        // 获取登录用户
        UserDTO user = UserHolder.getUser();
        post.setUserId(user.getId());
        // 如果没有店铺信息，返回错误
        if (post.getCampusServiceId() == null) {
            return Result.fail("Please bind a campus service first");
        }
        // 保存探店博文
        boolean isSuccess = save(post);
        if (!isSuccess) {
            return Result.fail("Create post failed");
        }
        // 找到所有粉丝并推送
        List<SocialFollow> follows = socialFollowService.query().eq("follow_user_id", user.getId()).list();
        for (SocialFollow follow : follows) {
            Long userId = follow.getUserId();
            String key =  RedisConstants.FEED_KEY + userId;
            stringRedisTemplate.opsForZSet().add(key, post.getId().toString(), System.currentTimeMillis());
        }

        // 返回id
        return Result.ok(post.getId());
    }

    @Override
    public Result queryPostFeed(Long max, Integer offset) {
        UserDTO user = UserHolder.getUser();
        if (user == null) {
            return Result.ok();
        }
        Long userId = user.getId();

        // 查询收件箱
        String key = RedisConstants.FEED_KEY + userId;
        Set<ZSetOperations.TypedTuple<String>> typedTuples = stringRedisTemplate.opsForZSet()
                .reverseRangeByScoreWithScores(key, 0, max, offset, 3);
        // 非空判断
        if (typedTuples == null || typedTuples.isEmpty()) {
            return Result.ok();
        }

        // 解析数据：blogId, minTime, offset
        List<Long> ids = new ArrayList<>(typedTuples.size());
        Long minTime = 0L;
        int newOffset = 1;
        for (ZSetOperations.TypedTuple<String> typedTuple : typedTuples) {
            String value = typedTuple.getValue();
            Double score = typedTuple.getScore();
            if (value != null) {
                ids.add(Long.valueOf(value));
            }
            if (score != null) {
                long time = score.longValue();
                if (time == minTime) {
                    newOffset++;
                } else {
                    minTime = time;
                    newOffset = 1;
                }
            }
        }

        // 查找 post
        List<CampusPost> posts = query().in("id", ids).last("order by field(id," + StrUtil.join(",", ids) + ")").list();
        // 查看 post 所属人以及是否被当前用户点赞
        posts.forEach(post -> {
            this.queryPostAuthor(post);
            this.isPostLiked(post);
        });

        // 封装返回
        return Result.ok(new ScrollResult(posts, minTime, newOffset));
    }

    private void queryPostAuthor(CampusPost post) {
        Long userId = post.getUserId();
        User user = userService.getById(userId);
        post.setName(user.getNickName());
        post.setIcon(user.getIcon());
    }
}






