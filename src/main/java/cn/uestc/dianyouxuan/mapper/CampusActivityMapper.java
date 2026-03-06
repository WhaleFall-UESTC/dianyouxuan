package cn.uestc.dianyouxuan.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import cn.uestc.dianyouxuan.entity.CampusActivity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 *  Mapper 鎺ュ彛
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
public interface CampusActivityMapper extends BaseMapper<CampusActivity> {

    List<CampusActivity> queryActivitiesByCampusService(@Param("campusServiceId") Long campusServiceId);
}






