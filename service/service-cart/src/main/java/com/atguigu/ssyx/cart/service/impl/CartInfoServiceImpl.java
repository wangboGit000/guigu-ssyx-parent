package com.atguigu.ssyx.cart.service.impl;

import com.atguigu.ssyx.cart.service.CartInfoService;
import com.atguigu.ssyx.client.product.ProductFeignClient;
import com.atguigu.ssyx.common.constant.RedisConst;
import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.enums.SkuType;
import com.atguigu.ssyx.model.order.CartInfo;
import com.atguigu.ssyx.model.product.SkuInfo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.BoundHashOperations;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Service
public class CartInfoServiceImpl implements CartInfoService {

    @Autowired
    private RedisTemplate redisTemplate;

    @Autowired
    private ProductFeignClient productFeignClient;

    //私有方法, 创建用户购物车在redis中hashMap的key(hashMap的名字)
    private String getCartKey(Long userId) {
        //redis库中hashMap的id为: user: + 当前用户id + :cart
        return RedisConst.USER_KEY_PREFIX + userId + RedisConst.USER_CART_KEY_SUFFIX;
    }

    //私有方法, 设置redis的hashMap购物车的过期时间
    private void setCartKeyExpire(String key) {
        redisTemplate.expire(key, RedisConst.USER_CART_EXPIRE, TimeUnit.SECONDS);
    }

    //添加或删除减少商品到购物车
    @Override
    public void addToCart(Long userId, Long skuId, Integer skuNum) {
        //调用私有方法, 传入用户id, 生成当前用户购物车redis的key
        String cartKey = this.getCartKey(userId);
        //通过cartKey当前用户购物车在redis库中的key, 获取redis中当前用户的购物车信息(这个是操作redis的hashMap,
        //执行这个方法, 不会获取或者创建hashMap)
        BoundHashOperations<String, String, CartInfo> boundHashOperations =
                redisTemplate.boundHashOps(cartKey);

        //定义CartInfo, 商品在购物车中信息对象
        CartInfo cartInfo = null;
        //查看当前操作的商品, 是否已经存在购物车中
        //如果已经存在购物车, 直接添加或删除减少商品数量即可
        if (boundHashOperations.hasKey(skuId.toString())) {
            //通过商品id, 获取当前商品对应的商品信息
            cartInfo = boundHashOperations.get(skuId.toString());

            //在之前购物车数量基础上, 增加skuNum数量, 等到当前商品在购物车中数量
            Integer currentNum = cartInfo.getSkuNum() + skuNum;
            //如果得到的数量, 小于或等于0, 直接将当前商品在购物车中删除, 并结束方法
            if (currentNum <= 0) {
                boundHashOperations.delete(skuId.toString());
                return;
            }

            //如果当前商品购买的数量, 大于限购数量, 抛出自定义异常, 提示购买个数不能大于限购个数
            if (currentNum > cartInfo.getPerLimit()) throw new SsyxException(ResultCodeEnum.SKU_LIMIT_ERROR);

            //更新商品信息
            cartInfo.setSkuNum(currentNum);
            cartInfo.setCurrentBuyNum(currentNum);
            cartInfo.setUpdateTime(new Date());
        } else {
            //如果当前购物车, 不存在当前操作的商品
            //创建CartInfo对象
            cartInfo = new CartInfo();

            //远程调用, 通过当前商品id, 获取当前商品信息
            SkuInfo skuInfo = productFeignClient.getSkuInfo(skuId);
            //查不到当前商品信息, 抛出异常
            if (skuInfo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);

            //通过工具拷贝skuInfo到cartInfo
            BeanUtils.copyProperties(skuInfo, cartInfo);
            //赋值其他属性
            cartInfo.setSkuId(skuId);
            cartInfo.setUserId(userId);
            cartInfo.setCartPrice(skuInfo.getPrice());
            cartInfo.setSkuNum(skuNum);
            cartInfo.setCurrentBuyNum(skuNum);
            cartInfo.setSkuType(SkuType.COMMON.getCode());
            //设置这个为1, 表示当前商品在购物车中默认结算
            cartInfo.setIsChecked(1);
            cartInfo.setStatus(1);
            cartInfo.setCreateTime(new Date());
            cartInfo.setUpdateTime(new Date());
        }

        //更新购物车当前商品信息
        //调用redis的方法, 更新购物车, put()方法: 存在skuId.toString()商品字段, 则更新; 不存在, 添加
        //put()方法: 存在boundHashOperations这个hashMap, 则直接添加到这个hashMap中, 不存在则在redis库中创建一个当前hashMap, 并添加到这个hashMap中
        boundHashOperations.put(skuId.toString(), cartInfo);
        //调用私有方法, 传入当前hashMap的名字key, 设置当前购物车在redis中的过期时间
        this.setCartKeyExpire(cartKey);
    }

    //删除购物车中当前skuId
    @Override
    public void deleteCart(Long userId, Long skuId) {
        //定义操作购物车的名为this.getCartKey(userId)的redis的hashMap集合
        BoundHashOperations<String, String, CartInfo> boundHashOperations =
                redisTemplate.boundHashOps(this.getCartKey(userId));

        //删除字段为skuId的购物车商品
        boundHashOperations.delete(skuId.toString());
    }

    //清空购物车
    @Override
    public void deleteAllCart(Long userId) {
        //在redis中, 删除当前用户整个购物车
        redisTemplate.delete(this.getCartKey(userId));
    }

    //批量删除购物车, 多个skuId
    @Override
    public void batchDeleteCart(Long userId, List<Long> skuIdList) {
        //定义操作购物车的名为this.getCartKey(userId)的redis的hashMap集合
        BoundHashOperations<String, String, CartInfo> boundHashOperations =
                redisTemplate.boundHashOps(this.getCartKey(userId));

        //循环遍历skuIdList, 批量删除购物车中商品
        for (Long skuId : skuIdList) boundHashOperations.delete(skuId.toString());
    }

    //购物车列表
    @Override
    public List<CartInfo> getCartList(Long userId) {
        //创建list集合, 用户存放查到的当前用户购物车信息
        List<CartInfo> cartInfoList = new ArrayList<>();
        //如果没传用户id, 直接返回空集合
        if (userId == null) return cartInfoList;

        //从redis库中, 获取当前用户购物车信息
        BoundHashOperations<String, String, CartInfo> boundHashOperations =
                redisTemplate.boundHashOps(this.getCartKey(userId));
        cartInfoList = boundHashOperations.values();

        //得到的购物车是空的, 直接返回空集合
        if (CollectionUtils.isEmpty(cartInfoList)) return cartInfoList;
        //将购物车中商品降序排列(最后添加的商品时间放在最上边)
        cartInfoList.sort((o1, o2) -> o2.getCreateTime().compareTo(o1.getCreateTime()));

        //返回排序后的购物车信息
        return cartInfoList;
    }

    //设置当前商品在购物车选中状态
    @Override
    public void checkCart(Long userId, Long skuId, Integer isChecked) {
        //调用私有方法, 获取当前用户购物车在reids中的key
        String cartKey = this.getCartKey(userId);
        //从redis库中, 获取当前用户购物车信息
        BoundHashOperations<String, String, CartInfo> boundHashOperations =
                redisTemplate.boundHashOps(cartKey);

        //找到当前购物车中要操作的商品
        CartInfo cartInfo = boundHashOperations.get(skuId.toString());
        //找不到商品, 抛出异常
        if (cartInfo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);
        //设置当前商品, 在购物车中选择状态
        cartInfo.setIsChecked(isChecked);

        //将商品重新返回购物车
        boundHashOperations.put(skuId.toString(), cartInfo);
        //调用私有方法, 刷新购物车在redis库中存在时间
        this.setCartKeyExpire(cartKey);
    }

    //设置购物车全部商品选中状态
    @Override
    public void checkAllCart(Long userId, Integer isChecked) {
        //调用私有方法, 获取当前用户购物车在reids中的key
        String cartKey = this.getCartKey(userId);
        //从redis库中, 获取当前用户购物车信息
        BoundHashOperations<String, String, CartInfo> boundHashOperations =
                redisTemplate.boundHashOps(cartKey);

        //获取用户购物车全部商品集合
        List<CartInfo> cartInfoList = boundHashOperations.values();
        //没有商品, 直接返回
        if (CollectionUtils.isEmpty(cartInfoList)) return;

        //创建map集合, 存放更新完成的购物车商品
        Map<String, CartInfo> cartInfoMap = new HashMap<>();
        //遍历集合
        for (CartInfo cartInfo : cartInfoList) {
            //设置商品选中状态, 并放入map集合
            cartInfo.setIsChecked(isChecked);
            cartInfoMap.put(cartInfo.getSkuId().toString(), cartInfo);
        }

        //更新购物车商品信息
        boundHashOperations.putAll(cartInfoMap);
        //调用私有方法, 刷新购物车在redis库中存在时间
        this.setCartKeyExpire(cartKey);
    }

    //批量设置购物车商品选中状态
    @Override
    public void batchCheckCart(List<Long> skuIdList,
                               Long userId,
                               Integer isChecked) {
        //调用私有方法, 获取当前用户购物车在reids中的key
        String cartKey = this.getCartKey(userId);
        //从redis库中, 获取当前用户购物车信息
        BoundHashOperations<String, String, CartInfo> boundHashOperations =
                redisTemplate.boundHashOps(cartKey);

        //将skuIdList转成string类型集合
        List<String> skuIdStrList = skuIdList.stream()
                .map(String::valueOf)
                .collect(Collectors.toList());
        //批量获取要更新的商品信息集合(如果找不到id对应的CartInfo, 那么返回的集合中CartInfo为null)
        List<CartInfo> cartInfoList = boundHashOperations.multiGet(skuIdStrList);

        //创建map集合, 存放更新完成的购物车商品
        Map<String, CartInfo> cartInfoMap = new HashMap<>();
        //遍历需要更改选中状态的商品
        for (CartInfo cartInfo : cartInfoList) {
            //商品不存在, 进行下一次循环
            if (cartInfo == null) continue;
            //设置选中状态, 并放入map集合
            cartInfo.setIsChecked(isChecked);
            cartInfoMap.put(cartInfo.getSkuId().toString(), cartInfo);
        }

        //更新购物车商品信息
        boundHashOperations.putAll(cartInfoMap);
        //调用私有方法, 刷新购物车在redis库中存在时间
        this.setCartKeyExpire(cartKey);
    }

    //获取当前用户购物车选中购物项
    @Override
    public List<CartInfo> getCartCheckedList(Long userId) {
        //从redis库中, 获取当前用户购物车信息
        BoundHashOperations<String, String, CartInfo> boundHashOperations =
                redisTemplate.boundHashOps(this.getCartKey(userId));
        //获取当前购物车全部商品(获取不到, 返回空集合)
        List<CartInfo> cartInfoList = boundHashOperations.values();

        //从购物车中筛选出选中的商品, 并返回(如果cartInfoList是空集合, 结果返回是空集合)
        return cartInfoList.stream()
                .filter(cartInfo -> cartInfo.getIsChecked() == 1)
                .collect(Collectors.toList());
    }

    //根据userId删除选中购物车记录
    @Override
    public void deleteCartChecked(Long userId) {
        //调用方法, 根据userId, 查询用户购物车中选中的商品集合
        List<CartInfo> cartInfoList = this.getCartCheckedList(userId);

        //获取所有选中商品的skuId集合
        List<String> skuIdList = cartInfoList.stream()
                .map(item -> item.getSkuId().toString())
                .collect(Collectors.toList());

        //从redis库中, 获取当前用户购物车信息
        BoundHashOperations<String, String, CartInfo> hashOperations =
                redisTemplate.boundHashOps(this.getCartKey(userId));
        //批量删除商品记录
        hashOperations.delete(skuIdList.toArray(new String[0]));
    }
}