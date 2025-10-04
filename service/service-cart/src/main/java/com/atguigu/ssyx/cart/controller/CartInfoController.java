package com.atguigu.ssyx.cart.controller;

import com.atguigu.ssyx.activity.client.ActivityFeignClient;
import com.atguigu.ssyx.cart.service.CartInfoService;
import com.atguigu.ssyx.common.auth.AuthContextHolder;
import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.model.order.CartInfo;
import com.atguigu.ssyx.vo.order.OrderConfirmVo;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/cart")
public class CartInfoController {

    @Autowired
    private CartInfoService cartInfoService;

    @Autowired
    private ActivityFeignClient activityFeignClient;

    @ApiOperation("添加或删除商品到购物车")
    @GetMapping("addToCart/{skuId}/{skuNum}")
    public Result<Boolean> addToCart(@PathVariable("skuId") Long skuId,
                                     @PathVariable("skuNum") Integer skuNum) {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 传入用户id, 商品id和添加数量(添加数量可能是负数)
        cartInfoService.addToCart(userId, skuId, skuNum);

        //操作成功
        return Result.ok(true);
    }

    @ApiOperation("根据skuId删除购物车")
    @DeleteMapping("deleteCart/{skuId}")
    public Result<Boolean> deleteCart(@PathVariable("skuId") Long skuId) {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 传入用户id和商品id, 删除购物车中当前商品
        cartInfoService.deleteCart(userId, skuId);

        //操作成功
        return Result.ok(true);
    }

    @ApiOperation("清空购物车")
    @DeleteMapping("deleteAllCart")
    public Result<Boolean> deleteAllCart() {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 传入用户id, 删除当前用户整个购物车
        cartInfoService.deleteAllCart(userId);

        //操作成功
        return Result.ok(true);
    }

    @ApiOperation("批量删除购物车多个skuId")
    @DeleteMapping("batchDeleteCart")
    public Result<Boolean> batchDeleteCart(@RequestBody List<Long> skuIdList) {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 传入用户id和要删除的商品id集合, 批量删除购物车商品
        cartInfoService.batchDeleteCart(userId, skuIdList);

        //操作成功
        return Result.ok(true);
    }

    @ApiOperation("购物车列表")
    @GetMapping("cartList")
    public Result<List<CartInfo>> cartList() {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 传入当前用户id, 获取用户购物车信息
        List<CartInfo> cartInfoList = cartInfoService.getCartList(userId);

        //返回当前用户购物车信息
        return Result.ok(cartInfoList);
    }

    @ApiOperation("查询带优惠卷的购物车")
    @GetMapping("activityCartList")
    public Result<OrderConfirmVo> activityCartList() {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用cartInfoService方法, 查询当前用户购物车信息, 并同构金额降序排列
        List<CartInfo> cartInfoList = cartInfoService.getCartList(userId);
        //远程调用, 传入购物车信息和当前用户id, 得到计算活动和优惠券后的购物车信息
        OrderConfirmVo orderTradeVo = activityFeignClient.findCartActivityAndCoupon(cartInfoList, userId);

        //结果返回
        return Result.ok(orderTradeVo);
    }

    @ApiOperation("根据商品skuId, 设置当前商品在购物车中选中状态")
    @GetMapping("checkCart/{skuId}/{isChecked}")
    public Result<Boolean> checkCart(@PathVariable Long skuId,
                                     @PathVariable Integer isChecked) {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 设置当前商品在购物车选中状态
        cartInfoService.checkCart(userId, skuId, isChecked);

        //操作成功
        return Result.ok(true);
    }

    @ApiOperation("设置购物车全部商品选中状态")
    @GetMapping("checkAllCart/{isChecked}")
    public Result<Boolean> checkAllCart(@PathVariable Integer isChecked) {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 设置购物车全部商品选中状态
        cartInfoService.checkAllCart(userId, isChecked);

        //操作成功
        return Result.ok(true);
    }

    @ApiOperation("批量设置购物车商品选中状态")
    @PostMapping("batchCheckCart/{isChecked}")
    public Result<Boolean> batchCheckCart(@RequestBody List<Long> skuIdList,
                                          @PathVariable Integer isChecked) {
        //通过threadlocal, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 批量设置购物车商品选中状态
        cartInfoService.batchCheckCart(skuIdList, userId, isChecked);

        //操作成功
        return Result.ok(true);
    }
}
