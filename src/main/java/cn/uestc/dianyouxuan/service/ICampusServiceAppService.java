package cn.uestc.dianyouxuan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.CampusService;

/**
 * <p>
 *  鏈嶅姟绫?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
public interface ICampusServiceAppService extends IService<CampusService> {

    Result queryById(Long id);

    Result update(CampusService campusService);
}






