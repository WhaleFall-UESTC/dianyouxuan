package com.hmdp.service.impl;

import cn.hutool.core.collection.ListUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSON;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.entity.Shop;
import com.hmdp.entity.ShopType;
import com.hmdp.mapper.ShopTypeMapper;
import com.hmdp.service.IShopTypeService;
import com.hmdp.utils.RedisConstants;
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
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;

    @Override
    public List<ShopType> queryTypeList() {
        // 查询缓存，有，直接返回
        String listStr = stringRedisTemplate.opsForValue().get(RedisConstants.CACHE_SHOPTYPE_LIST);
        if (StrUtil.isNotBlank(listStr)) {
            // 纯为了开发爽而已
            // 实际上 list 量稍微大点，这个耗时就是灾难，不如直接查数据库
            return JSONUtil.toList(listStr, ShopType.class);
        }

        // 没有，查询数据库
        List<ShopType> list = query().orderByAsc("sort").list();

        // 放回缓存之后返回
        stringRedisTemplate.opsForValue().set(RedisConstants.CACHE_SHOPTYPE_LIST, JSONUtil.toJsonStr(list));

        return list;
    }
}
