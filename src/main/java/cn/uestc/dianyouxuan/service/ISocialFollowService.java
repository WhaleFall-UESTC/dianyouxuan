package cn.uestc.dianyouxuan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.SocialFollow;

/**
 * <p>
 *  鏈嶅姟绫?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
public interface ISocialFollowService extends IService<SocialFollow> {

    Result follow(Long id, Boolean isFollow);

    Result isFollow(Long id);

    Result commonFollow(Long id);
}






