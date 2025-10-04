package com.atguigu.ssyx.home.service.impl;

import com.atguigu.ssyx.client.product.ProductFeignClient;
import com.atguigu.ssyx.client.search.SkuFeignClient;
import com.atguigu.ssyx.client.user.UserFeignClient;
import com.atguigu.ssyx.home.service.HomeService;
import com.atguigu.ssyx.model.product.Category;
import com.atguigu.ssyx.model.product.SkuInfo;
import com.atguigu.ssyx.model.search.SkuEs;
import com.atguigu.ssyx.vo.user.LeaderAddressVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class HomeServiceImpl implements HomeService {

    @Autowired
    private UserFeignClient userFeignClient;

    @Autowired
    private ProductFeignClient productFeignClient;

    @Autowired
    private SkuFeignClient skuFeignClient;

    //通过当前用户id, 查询数据显示在首页的页面
    @Override
    public Map<String, Object> homeData(Long userId) {
        //远程调用, 通过当前用户userId, 查询默认的团长信息和提货点(没有默认的就查不到)
        LeaderAddressVo leaderAddressVo = userFeignClient.getUserAddressByUserId(userId);

        //远程调用, 查询所有分类列表
        List<Category> categoryList = productFeignClient.findAllCategoryList();

        //远程调用, 查询新人专享商品信息(库存最多的前三件)
        List<SkuInfo> newPersonSkuInfoList = productFeignClient.findNewPersonSkuInfoList();

        //远程调用, 获取最火的前10个爆款商品的列表信息(使用springdata查询es)
        List<SkuEs> hotSkuList = skuFeignClient.findHotSkuList();

        //创建map集合
        Map<String, Object> result = new HashMap<>();
        //封装查询到的数据
        result.put("leaderAddressVo", leaderAddressVo);
        result.put("categoryList", categoryList);
        result.put("newPersonSkuInfoList", newPersonSkuInfoList);
        result.put("hotSkuList", hotSkuList);

        //将map返回
        return result;
    }
}
