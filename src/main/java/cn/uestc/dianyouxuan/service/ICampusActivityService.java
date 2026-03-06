package cn.uestc.dianyouxuan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.CampusActivity;

/**
 * <p>
 *  鏈嶅姟绫?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
public interface ICampusActivityService extends IService<CampusActivity> {

    Result queryActivitiesByCampusService(Long campusServiceId);

    void addFlashActivity(CampusActivity activity);
}






