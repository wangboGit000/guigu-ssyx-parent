package com.atguigu.ssyx.product.controller;

import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.product.Attr;
import com.atguigu.ssyx.product.service.AttrService;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 商品属性 前端控制器
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@RestController
@RequestMapping("/admin/product/attr")
//@CrossOrigin
public class AttrController {

    @Autowired
    private AttrService attrService;

    @ApiOperation("根据分组id查询属性列表")
    @GetMapping("{groupId}")
    public Result<List<Attr>> getList(@PathVariable Long groupId) {
        //调用service, 查询属性列表
        List<Attr> list = attrService.getListByGroupId(groupId);

        //查询结果返回
        return Result.ok(list);
    }

    @ApiOperation("查询属性信息")
    @GetMapping("get/{id}")
    public Result<Attr> get(@PathVariable Long id) {
        //调用service, 查询属性信息
        Attr attr = attrService.getById(id);

        //查询结果返回
        return Result.ok(attr);
    }

    @ApiOperation("保存属性信息")
    @PostMapping("save")
    public Result<Boolean> save(@RequestBody Attr attr) {
        //调用service, 保存属性信息
        boolean isSuccess = attrService.save(attr);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("更新属性信息")
    @PutMapping("update")
    public Result<Boolean> update(@RequestBody Attr attr) {
        //调用service, 更新属性信息
        boolean isSuccess = attrService.updateById(attr);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除属性信息")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> remove(@PathVariable Long id) {
        //调用service, 删除属性信息
        boolean isSuccess = attrService.removeById(id);

        //操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("批量删除属性信息")
    @DeleteMapping("batchRemove")
    public Result<Boolean> removeRows(@RequestBody List<Long> ids) {
        //调用service, 批量删除属性信息
        boolean isSuccess = attrService.removeByIds(ids);

        //操作结果返回
        return Result.ok(isSuccess);
    }
}

