package com.atguigu.ssyx.product.controller;

import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.product.service.SkuInfoService;
import com.atguigu.ssyx.vo.product.SkuInfoQueryVo;
import com.atguigu.ssyx.vo.product.SkuInfoVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * sku信息 前端控制器
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@RestController
@RequestMapping("/admin/product/skuInfo")
//@CrossOrigin
public class SkuInfoController {

    @Autowired
    private SkuInfoService skuInfoService;

    @ApiOperation("sku列表分页查询")
    @GetMapping("{current}/{limit}")
    public Result<IPage<SkuInfo>> list(@PathVariable Long current, //当前页码
                                       @PathVariable Long limit, //每页条数
                                       SkuInfoQueryVo skuInfoQueryVo) {
        //创建page分页对象, 并传入分页信息
        Page<SkuInfo> page = new Page<>(current, limit);
        //调用service, 分页查询sku列表
        IPage<SkuInfo> result = skuInfoService.selectPageSkuInfo(page, skuInfoQueryVo);

        //查询结果返回
        return Result.ok(result);
    }

    @ApiOperation("添加sku信息")
    @PostMapping("save")
    public Result<Boolean> save(@RequestBody SkuInfoVo skuInfoVo) {
        //调用service, 保存sku信息(保存4张表)
        boolean isSuccess = skuInfoService.saveSkuInfo(skuInfoVo);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("获取sku信息")
    @GetMapping("get/{id}")
    public Result<SkuInfoVo> get(@PathVariable Long id) {
        //调用service, 获取sku信息
        SkuInfoVo skuInfoVo = skuInfoService.getSkuInfoVo(id);

        //查询结果返回
        return Result.ok(skuInfoVo);
    }

    @ApiOperation("更新sku信息")
    @PutMapping("update")
    public Result<Boolean> update(@RequestBody SkuInfoVo skuInfoVo) {
        //调用service, 更新sku信息
        boolean isSuccess = skuInfoService.updateSkuInfoVo(skuInfoVo);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除sku信息")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> remove(@PathVariable Long id) {
        //调用service, 删除sku信息
        boolean isSuccess = skuInfoService.removeSkuInfo(id);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("批量删除sku信息")
    @DeleteMapping("batchRemove")
    public Result<Boolean> removeRows(@RequestBody List<Long> ids) {
        //调用service, 批量删除sku信息
        boolean isSuccess = skuInfoService.batchRemove(ids);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("商品上架")
    @GetMapping("publish/{id}/{status}")
    public Result<Boolean> publish(@PathVariable Long id,
                                   @PathVariable Integer status) {
        //调用service, 上下架商品
        boolean isSuccess = skuInfoService.publish(id, status);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("商品审核")
    @GetMapping("check/{id}/{status}")
    public Result<Boolean> check(@PathVariable Long id,
                                 @PathVariable Integer status) {
        //调用service, 商品审核
        boolean isSuccess = skuInfoService.check(id, status);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("新人专享")
    @GetMapping("isNewPerson/{id}/{status}")
    public Result<Boolean> isNewPerson(@PathVariable Long id,
                                       @PathVariable Integer status) {
        //调用service, 新人专享
        boolean isSuccess = skuInfoService.isNewPerson(id, status);

        //操作结果返回
        return Result.ok(isSuccess);
    }
}

