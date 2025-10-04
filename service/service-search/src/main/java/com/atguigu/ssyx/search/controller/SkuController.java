package com.atguigu.ssyx.search.controller;

import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.search.SkuEs;
import com.atguigu.ssyx.search.service.SkuService;
import com.atguigu.ssyx.vo.search.SkuEsQueryVo;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/search/sku")
//@CrossOrigin
public class SkuController {

    @Autowired
    private SkuService skuService;

    @ApiOperation("上架")
    @GetMapping("inner/upprSku/{skuId}")
    public Result<Boolean> upperSku(@PathVariable Long skuId) {
        //调用service, 上架
        Boolean isSuccess = skuService.upperSku(skuId);

        //将操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("下架")
    @GetMapping("inner/lowerSku/{skuId}")
    public Result<Boolean> lowerSku(@PathVariable Long skuId) {
        //调用service, 下架商品
        Boolean isSuccess = skuService.lowerSku(skuId);

        //将操作结果返回
        return Result.ok(isSuccess);
    }

    @ApiOperation("查询分类商品列表(通过springdata分页查询es里面数据)")
    @GetMapping("{current}/{limit}")
    public Result<Page<SkuEs>> listSku(@PathVariable("current") Integer current,
                                       @PathVariable("limit") Integer limit,
                                       SkuEsQueryVo skuEsQueryVo) {
        //创建springdata分页对象Pageable(springdata的分页查询, 当前页要 - 1)
        Pageable pageable = PageRequest.of(current - 1, limit);
        //调用service, 查询分类商品列表, 传入分页对象和vo对象, 并将结果返回
        Page<SkuEs> result = skuService.search(pageable, skuEsQueryVo);

        //查询结果返回
        return Result.ok(result);
    }
}
