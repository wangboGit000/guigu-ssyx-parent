package com.atguigu.ssyx.product.controller;

import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.product.Category;
import com.atguigu.ssyx.product.service.CategoryService;
import com.atguigu.ssyx.vo.product.CategoryQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * <p>
 * 商品三级分类 前端控制器
 * </p>
 *
 * @author atguigu
 * @since 2023-04-04
 */
@RestController
@RequestMapping("/admin/product/category")
//@CrossOrigin
public class CategoryController {

    @Autowired
    private CategoryService categoryService;

    @ApiOperation("商品分类列表")
    @GetMapping("{current}/{limit}")
    public Result<IPage<Category>> list(@PathVariable Long current, //当前页码
                                        @PathVariable Long limit, //每页条数
                                        CategoryQueryVo categoryQueryVo) {
        //创建page分页对象, 并传入分页信息
        Page<Category> page = new Page<>(current, limit);
        //调用service, 分页查询, 返回ipage对象
        IPage<Category> result = categoryService.selectPageCategory(page, categoryQueryVo);

        //查到结果返回
        return Result.ok(result);
    }

    @ApiOperation("获取商品信息")
    @GetMapping("get/{id}")
    public Result<Category> getById(@PathVariable Long id) {
        //调用mp, 获取商品信息
        Category category = categoryService.getById(id);

        //查到结果返回
        return Result.ok(category);
    }

    @ApiOperation("添加商品信息")
    @PostMapping("save")
    public Result<Boolean> save(@RequestBody Category category) {
        //调用mp, 保存商品信息
        boolean isSuccess = categoryService.save(category);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("更新商品信息")
    @PutMapping("update")
    public Result<Boolean> updateById(@RequestBody Category category) {
        //调用mp, 更新商品信息
        boolean isSuccess = categoryService.updateById(category);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("删除商品信息")
    @DeleteMapping("remove/{id}")
    public Result<Boolean> delete(@PathVariable Long id) {
        //调用mp, 删除商品信息
        boolean isSuccess = categoryService.removeById(id);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("批量删除商品信息")
    @DeleteMapping("batchRemove")
    public Result<Boolean> removeRows(@RequestBody List<Long> ids) {
        //调用mp, 批量删除商品信息
        boolean isSuccess = categoryService.removeByIds(ids);

        //返回操作结果
        return Result.ok(isSuccess);
    }

    @ApiOperation("查询所有商品")
    @GetMapping("findAllList")
    public Result<List<Category>> findAllList() {
        //调用mp, 查询所有商品
        List<Category> list = categoryService.list();

        //查到结果返回
        return Result.ok(list);
    }
}

