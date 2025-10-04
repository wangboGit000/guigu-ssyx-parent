package com.atguigu.ssyx.product.api;

import com.atguigu.ssyx.model.product.Category;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.product.service.CategoryService;
import com.atguigu.ssyx.product.service.SkuInfoService;
import com.atguigu.ssyx.vo.product.SkuInfoVo;
import com.atguigu.ssyx.vo.product.SkuStockLockVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/product/attr")
public class ProductInnerController {

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private SkuInfoService skuInfoService;

    //根据分类id获取分类信息
    @GetMapping("inner/getCategory/{categoryId}")
    public Category getCategory(@PathVariable("categoryId") Long categoryId) {
        //调用mp, 根据分类id查询分类信息并返回
        return categoryService.getById(categoryId);
    }

    //批量查询分类信息
    @PostMapping("inner/findCategoryList")
    public List<Category> findCategoryList(@RequestBody List<Long> ids) {
        //调用map, 批量查询分类信息, 并返回
        return categoryService.listByIds(ids);
    }

    //根据skuid获取sku信息
    @GetMapping("inner/getSkuInfo/{skuId}")
    public SkuInfo getSkuInfo(@PathVariable("skuId") Long skuId) {
        //调用mp, 根据分类id查询分类信息并返回
        return skuInfoService.getById(skuId);
    }

    //批量查询sku商品信息
    @PostMapping("inner/findSkuInfoList")
    public List<SkuInfo> findSkuInfoList(@RequestBody List<Long> ids) {
        //调用map, 批量查询商品信息, 并返回
        return skuInfoService.listByIds(ids);
    }

    //模糊查询sku商品信息
    @GetMapping("inner/findSkuInfoByKeyword/{keyword}")
    public List<SkuInfo> findSkuInfoByKeyword(@PathVariable("keyword") String keyword) {
        //调用service, 模糊查询商品信息, 并返回查询结果
        return skuInfoService.findSkuInfoByKeyword(keyword);
    }

    //查询所有分类列表
    @GetMapping("inner/findAllCategoryList")
    public List<Category> findAllCategoryList() {
        //调用mp, 查询所有分类列表, 并返回
        return categoryService.list();
    }

    //获取新人专享商品
    @GetMapping("inner/findNewPersonSkuInfoList")
    public List<SkuInfo> findNewPersonSkuInfoList() {
        //调用service, 获取新人专享商品列表(获取前三个), 并返回
        return skuInfoService.findNewPersonSkuInfoList();
    }

    //获取SkuInfoVo信息
    @GetMapping("inner/getSkuInfoVo/{skuId}")
    public SkuInfoVo getSkuInfoVo(@PathVariable("skuId") Long skuId) {
        //调用service, 通过商品id, 获取商品的vo信息, 得到的vo结果返回
        return skuInfoService.getSkuInfoVo(skuId);
    }

    //验证和锁定库存
    @PostMapping("inner/checkAndLock/{orderNo}")
    public Boolean checkAndLock(@RequestBody List<SkuStockLockVo> skuStockLockVoList,
                                @PathVariable("orderNo") String orderNo) {
        //调用service, 验证并锁定库存, 并将操作结果返回
        return skuInfoService.checkAndLock(skuStockLockVoList, orderNo);
    }
}
