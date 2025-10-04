package com.atguigu.ssyx.client.product;

import com.atguigu.ssyx.model.product.Category;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.vo.product.SkuInfoVo;
import com.atguigu.ssyx.vo.product.SkuStockLockVo;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

//value = "service-product"表示, 知道服务在哪(通过nacos, 找到对应的服务)
@FeignClient(value = "service-product")
public interface ProductFeignClient {
    //验证和锁定库存
    @PostMapping("/api/product/attr/inner/checkAndLock/{orderNo}")
    Boolean checkAndLock(@RequestBody List<SkuStockLockVo> skuStockLockVoList,
                         @PathVariable("orderNo") String orderNo);

    //根据skuId获取sku信息
    @GetMapping("/api/product/attr/inner/getSkuInfoVo/{skuId}")
    SkuInfoVo getSkuInfoVo(@PathVariable("skuId") Long skuId);

    //获取新人专享商品
    @GetMapping("/api/product/attr/inner/findNewPersonSkuInfoList")
    List<SkuInfo> findNewPersonSkuInfoList();

    //查询所有分类
    @GetMapping("/api/product/attr/inner/findAllCategoryList")
    List<Category> findAllCategoryList();

    //批量查询分类信息
    @PostMapping("/api/product/attr/inner/findCategoryList")
    List<Category> findCategoryList(@RequestBody List<Long> ids);

    //模糊查询sku商品信息
    @GetMapping("/api/product/attr/inner/findSkuInfoByKeyword/{keyword}")
    List<SkuInfo> findSkuInfoByKeyword(@PathVariable("keyword") String keyword);

    //批量查询sku商品信息
    @PostMapping("/api/product/attr/inner/findSkuInfoList")
    List<SkuInfo> findSkuInfoList(@RequestBody List<Long> ids);

    //根据id查询分类信息
    @GetMapping("/api/product/attr/inner/getCategory/{categoryId}")
    Category getCategory(@PathVariable("categoryId") Long categoryId);

    //根据id查询sku信息
    @GetMapping("/api/product/attr/inner/getSkuInfo/{skuId}")
    SkuInfo getSkuInfo(@PathVariable("skuId") Long skuId);
}
