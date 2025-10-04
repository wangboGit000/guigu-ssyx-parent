package com.atguigu.ssyx.search.api;

import com.atguigu.ssyx.model.search.SkuEs;
import com.atguigu.ssyx.search.service.SkuService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/search/sku")
public class SkuApiController {

    @Autowired
    private SkuService skuService;

    //获取爆款商品(最火的前10个)
    @GetMapping("inner/findHotSkuList")
    public List<SkuEs> findHotSkuList() {
        //调用service, 获取爆款商品, 结果返回
        return skuService.findHotSkuList();
    }

    //更新商品热度
    @GetMapping("inner/incrHotScore/{skuId}")
    public Boolean incrHotScore(@PathVariable("skuId") Long skuId) {
        //调用service, 更新商品热度, 并将操作结果返回
        skuService.incrHotScore(skuId);
        return true;
    }
}
