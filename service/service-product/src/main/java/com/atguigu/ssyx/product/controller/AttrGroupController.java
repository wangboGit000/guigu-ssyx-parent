package com.atguigu.ssyx.product.controller;

import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.product.AttrGroup;
import com.atguigu.ssyx.product.service.AttrGroupService;
import com.atguigu.ssyx.vo.product.AttrGroupQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 属性分组 前端控制器
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@RestController
@RequestMapping("/admin/product/attrGroup")
//@CrossOrigin
public class AttrGroupController {

    @Autowired
    private AttrGroupService attrGroupService;

    @ApiOperation("分页查询平台属性列表")
    @GetMapping("{current}/{limit}")
    public Result<IPage<AttrGroup>> list(@PathVariable Long current, //当前页码
                                         @PathVariable Long limit, //每页条数
                                         AttrGroupQueryVo attrGroupQueryVo) {
        //创建page分页对象, 并传入分页信息
        Page<AttrGroup> page = new Page<>(current, limit);
        //调用service, 分页查询, 返回ipage对象
        IPage<AttrGroup> result = attrGroupService.selectPageAttrGroup(page, attrGroupQueryVo);

        //查到结果返回
        return Result.ok(result);
    }

    @ApiOperation("查询全部平台属性列表(降序排列)")
    @GetMapping("findAllList")
    public Result<List<AttrGroup>> findAllList() {
        //调用service, 查询全部平台属性列表
        List<AttrGroup> list = attrGroupService.findAllList();

        //查到结果返回
        return Result.ok(list);
    }

    @ApiOperation("查询平台信息")
    @GetMapping("get/{id}")
    public Result<AttrGroup> get(@PathVariable Long id) {
        //调用mp, 查询平台信息
        AttrGroup attrGroup = attrGroupService.getById(id);

        //查到结果返回
        return Result.ok(attrGroup);
    }

    @ApiOperation("保存平台信息")
    @PostMapping("save")
    public Result<Boolean> save(@RequestBody AttrGroup attrGroup) {
        //调用mp, 保存平台信息
        boolean isSuccess = attrGroupService.save(attrGroup);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("更新平台信息")
    @PutMapping("update")
    public Result<Boolean> update(@RequestBody AttrGroup attrGroup) {
        //调用mp, 更新平台信息
        boolean isSuccess = attrGroupService.updateById(attrGroup);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除平台信息")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> remove(@PathVariable Long id) {
        //调用mp, 删除平台信息
        boolean isSuccess = attrGroupService.removeById(id);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("批量删除平台信息")
    @DeleteMapping("batchRemove")
    public Result<Boolean> removeRows(@RequestBody List<Long> ids) {
        //调用mp, 批量删除平台信息
        boolean isSuccess = attrGroupService.removeByIds(ids);

        //返回操作结果
        return Result.ok(isSuccess);
    }
}

