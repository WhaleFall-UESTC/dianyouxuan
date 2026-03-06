package cn.uestc.dianyouxuan.service;

import com.baomidou.mybatisplus.extension.service.IService;
import cn.uestc.dianyouxuan.entity.ServiceCategory;

import java.util.List;

/**
 * <p>
 *  鏈嶅姟绫?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
public interface IServiceCategoryService extends IService<ServiceCategory> {

    List<ServiceCategory> queryTypeList();
}






