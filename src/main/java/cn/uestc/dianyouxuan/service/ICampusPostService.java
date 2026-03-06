package cn.uestc.dianyouxuan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.CampusPost;

/**
 * <p>
 *  鏈嶅姟绫?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
public interface ICampusPostService extends IService<CampusPost> {

    Result queryById(Long id);

    Result likePost(Long id);

    Result queryHot(Integer current);

    Result queryLikes(Long id);

    Result publishPost(CampusPost post);

    Result queryPostFeed(Long max, Integer offset);
}






