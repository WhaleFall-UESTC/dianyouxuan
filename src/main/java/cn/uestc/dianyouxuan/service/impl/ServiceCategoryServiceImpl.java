package cn.uestc.dianyouxuan.service.impl;

import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSON;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import cn.uestc.dianyouxuan.entity.CampusService;
import cn.uestc.dianyouxuan.entity.ServiceCategory;
import cn.uestc.dianyouxuan.mapper.ServiceCategoryMapper;
import cn.uestc.dianyouxuan.service.IServiceCategoryService;
import cn.uestc.dianyouxuan.utils.RedisConstants;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Service
public class ServiceCategoryServiceImpl extends ServiceImpl<ServiceCategoryMapper, ServiceCategory> implements IServiceCategoryService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public List<ServiceCategory> queryTypeList() {
        // 查询缓存，有则直接返回
        String listStr = stringRedisTemplate.opsForValue().get(RedisConstants.CACHE_SERVICE_CATEGORY_LIST);
        if (StrUtil.isNotBlank(listStr)) {
            // 纯为了开发爽而已
            // 实际上 list 量稍微大点，这个耗时就是灾难，不如直接查数据库
            return JSONUtil.toList(listStr, ServiceCategory.class);
        }

        // 没有，查询数据库
        List<ServiceCategory> list = query().orderByAsc("sort").list();

        // 放回缓存之后返回
        stringRedisTemplate.opsForValue().set(RedisConstants.CACHE_SERVICE_CATEGORY_LIST, JSONUtil.toJsonStr(list));

        return list;
    }
}






