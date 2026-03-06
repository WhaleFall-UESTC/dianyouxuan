package cn.uestc.dianyouxuan.controller;


import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import cn.uestc.dianyouxuan.dto.Result;
import cn.uestc.dianyouxuan.entity.CampusService;
import cn.uestc.dianyouxuan.service.ICampusServiceAppService;
import cn.uestc.dianyouxuan.utils.SystemConstants;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;

/**
 * <p>
 * 前端控制器
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@RestController
@RequestMapping("/campus-service")
public class CampusServiceController {

    @Resource
    public ICampusServiceAppService campusServiceAppService;

    /**
     * 根据id查询商铺信息
     * @param id 商铺id
     * @return 商铺详情数据
     */
    @GetMapping("/{id}")
    public Result queryCampusServiceById(@PathVariable("id") Long id) {
        return campusServiceAppService.queryById(id);
    }

    /**
     * 新增商铺信息
     * @param campusService 商铺数据
     * @return 商铺id
     */
    @PostMapping
    public Result saveCampusService(@RequestBody CampusService campusService) {
        // 写入数据
        campusServiceAppService.save(campusService);
        // 返回店铺id
        return Result.ok(campusService.getId());
    }

    /**
     * 更新商铺信息
     * @param campusService 商铺数据
     * @return Result
     */
    @PutMapping
    public Result updateCampusService(@RequestBody CampusService campusService) {
        // 写入数据
        return campusServiceAppService.update(campusService);
    }

    /**
     * 根据商铺类型分页查询商铺信息
     * @param typeId 商铺类型
     * @param current 页码
     * @return 商铺列表
     */
    @GetMapping("/of/type")
    public Result queryCampusServicesByType(
            @RequestParam("typeId") Integer typeId,
            @RequestParam(value = "current", defaultValue = "1") Integer current
    ) {
        // 根据类型分页查询
        Page<CampusService> page = campusServiceAppService.query()
                .eq("type_id", typeId)
                .page(new Page<>(current, SystemConstants.DEFAULT_PAGE_SIZE));
        // 返回数据
        return Result.ok(page.getRecords());
    }

    /**
     * 根据商铺名称关键字分页查询商铺信息
     * @param name 商铺名称关键字
     * @param current 页码
     * @return 商铺列表
     */
    @GetMapping("/of/name")
    public Result queryCampusServicesByName(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "current", defaultValue = "1") Integer current
    ) {
        // 根据类型分页查询
        Page<CampusService> page = campusServiceAppService.query()
                .like(StrUtil.isNotBlank(name), "name", name)
                .page(new Page<>(current, SystemConstants.MAX_PAGE_SIZE));
        // 返回数据
        return Result.ok(page.getRecords());
    }
}








