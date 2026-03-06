package cn.uestc.dianyouxuan.service.impl;

import cn.hutool.core.bean.BeanUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.dto.UserDTO;
import cn.uestc.dianyouxuan.entity.SocialFollow;
import cn.uestc.dianyouxuan.entity.User;
import cn.uestc.dianyouxuan.mapper.SocialFollowMapper;
import cn.uestc.dianyouxuan.service.ISocialFollowService;
import cn.uestc.dianyouxuan.service.IUserService;
import cn.uestc.dianyouxuan.utils.UserHolder;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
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
public class SocialFollowServiceImpl extends ServiceImpl<SocialFollowMapper, SocialFollow> implements ISocialFollowService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private IUserService userService;

    @Override
    public Result follow(Long id, Boolean isFollow) {
        Long userId = UserHolder.getUser().getId();
        // 此操作是关注还是取关
        if (isFollow) {
            // 新增 follow 数据
            SocialFollow follow = new SocialFollow();
            follow.setUserId(userId);
            follow.setFollowUserId(id);
            boolean isSuccess = save(follow);
            if (isSuccess) {
                stringRedisTemplate.opsForSet().add("follows:" + userId, id.toString());
            }
        } else {
            // 取关，删除
            boolean isSuccess = remove(new QueryWrapper<SocialFollow>().eq("user_id", userId).eq("follow_user_id", id));
            if (isSuccess) {
                stringRedisTemplate.opsForSet().remove("follows:" + userId, id.toString());
            }
        }
        return Result.ok();
    }

    @Override
    public Result isFollow(Long id) {
        Long userId = UserHolder.getUser().getId();
        // 1. 查询是否关注
//        Long count = query().eq("user_id", userId).eq("follow_user_id", id).count();
        // 3. 判断
//        return Result.ok(count > 0);

        return Result.ok(stringRedisTemplate.opsForSet().isMember("follows:" + userId, id.toString()));
    }

    @Override
    public Result commonFollow(Long id) {
        Long userId = UserHolder.getUser().getId();
        Set<String> intersect = stringRedisTemplate.opsForSet().intersect("follows:" + userId, "follows:" + id);

        if (intersect == null || intersect.isEmpty()) {
            return Result.ok();
        }

        List<Long> userIds = intersect.stream().map(Long::valueOf).collect(Collectors.toList());
        List<User> users = userService.listByIds(userIds);

        return Result.ok(users.stream()
                .map(user -> BeanUtil.copyProperties(user, UserDTO.class))
                .collect(Collectors.toList()));
    }
}






