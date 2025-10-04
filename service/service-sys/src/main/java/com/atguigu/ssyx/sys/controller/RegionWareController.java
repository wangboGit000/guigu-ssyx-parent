package com.atguigu.ssyx.sys.controller;

import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.sys.RegionWare;
import com.atguigu.ssyx.sys.service.RegionWareService;
import com.atguigu.ssyx.vo.sys.RegionWareQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 城市仓库关联表 前端控制器
 * </p>
 *
 * @author atguigu
 * @since 2023-04-03
 */
@Api(tags = "开通区域接口")
@RestController
@RequestMapping("/admin/sys/regionWare")
//@CrossOrigin
public class RegionWareController {

    @Autowired
    private RegionWareService regionWareService;

    @ApiOperation("开通区域列表")
    @GetMapping("{current}/{limit}")
    public Result<IPage<RegionWare>> list(@PathVariable Long current, //当前页码
                                          @PathVariable Long limit, //每页条数
                                          RegionWareQueryVo regionWareQueryVo) {
        //创建page分页对象, 并传入分页信息
        Page<RegionWare> page = new Page<>(current, limit);
        //调用service, 分页查询, 返回ipage对象
        IPage<RegionWare> result = regionWareService.selectPageRegionWare(page, regionWareQueryVo);

        //查到结果返回
        return Result.ok(result);
    }

    @ApiOperation("添加开通区域")
    @PostMapping("save")
    public Result<Boolean> save(@RequestBody RegionWare regionWare) {
        //调用service, 添加区域
        boolean isSuccess = regionWareService.saveRegionWare(regionWare);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除开通区域")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> remove(@PathVariable Long id) {
        //执行mp, 删除开通区域
        boolean isSuccess = regionWareService.removeById(id);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("取消开通区域")
    @PostMapping("updateStatus/{id}/{status}")
    public Result<Boolean> updateStatus(@PathVariable Long id, @PathVariable Integer status) {
        //调用service, 更新开通区域状态
        boolean isSuccess = regionWareService.updateStatus(id, status);

        //操作结果返回
        return Result.ok(isSuccess);
    }
}

