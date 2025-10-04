package com.atguigu.ssyx.home.service.impl;

import com.atguigu.ssyx.activity.client.ActivityFeignClient;
import com.atguigu.ssyx.client.product.ProductFeignClient;
import com.atguigu.ssyx.client.search.SkuFeignClient;
import com.atguigu.ssyx.home.service.ItemService;
import com.atguigu.ssyx.vo.product.SkuInfoVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadPoolExecutor;

@Service
public class ItemServiceImpl implements ItemService {

    @Autowired
    private ProductFeignClient productFeignClient;

    @Autowired
    private ActivityFeignClient activityFeignClient;

    @Autowired
    private SkuFeignClient skuFeignClient;

    @Resource
    private ThreadPoolExecutor threadPoolExecutor;

    //查询当前用户的当前商品详情信息
    @Override
    public Map<String, Object> item(Long skuId, Long userId) {
        //创建map集合, 存放查询的详情信息
        Map<String, Object> result = new HashMap<>();

        //开启多线程, 通过skuId查询当前商品vo信息
        CompletableFuture<Void> skuInfocompletableFuture =
                CompletableFuture.runAsync(() -> {
                    //远程调用获取sku对应数据
                    SkuInfoVo skuInfoVo = productFeignClient.getSkuInfoVo(skuId);
                    //结果存入map集合
                    result.put("skuInfoVo", skuInfoVo);
                }, threadPoolExecutor);

        //开启多线程, 通过skuId和userId, 查询对应优惠卷信息
        CompletableFuture<Void> activityCompletableFuture = CompletableFuture.runAsync(() -> {
            //远程调用获取当前用户对应当前商品的优惠卷信息
            Map<String, Object> activityMap = activityFeignClient.findActivityAndCoupon(skuId, userId);
            //结果存入map集合
            result.putAll(activityMap);
        }, threadPoolExecutor);

        //开启多线程, 更新当前商品热度
        CompletableFuture<Void> hotCompletableFuture = CompletableFuture.runAsync(() -> {
            //远程调用更新热度
            skuFeignClient.incrHotScore(skuId);
        }, threadPoolExecutor);

        //等待上面三个多线程全部执行完
        CompletableFuture.allOf(
                skuInfocompletableFuture,
                activityCompletableFuture,
                hotCompletableFuture
        ).join();

        //将当前用户的当前商品详情信息, 最终结果返回
        return result;
    }
}
