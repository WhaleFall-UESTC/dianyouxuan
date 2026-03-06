package cn.uestc.dianyouxuan.controller;


import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.ServiceCategory;
import cn.uestc.dianyouxuan.service.IServiceCategoryService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.List;

/**
 * <p>
 * 鍓嶇鎺у埗鍣?
 * </p>
 *
 * @author 铏庡摜
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/service-category")
public class ServiceCategoryController {
    @Resource
    private IServiceCategoryService typeService;

    @GetMapping("list")
    public Result queryTypeList() {
        List<ServiceCategory> typeList = typeService.queryTypeList();
        return Result.ok(typeList);
    }
}








