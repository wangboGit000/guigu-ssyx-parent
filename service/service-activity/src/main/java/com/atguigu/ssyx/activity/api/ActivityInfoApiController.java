package com.atguigu.ssyx.activity.api;

import com.atguigu.ssyx.activity.service.ActivityInfoService;
import com.atguigu.ssyx.activity.service.CouponInfoService;
import com.atguigu.ssyx.model.activity.CouponInfo;
import com.atguigu.ssyx.model.order.CartInfo;
import com.atguigu.ssyx.vo.order.CartInfoVo;
import com.atguigu.ssyx.vo.order.OrderConfirmVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/activity")
public class ActivityInfoApiController {

    @Autowired
    private ActivityInfoService activityInfoService;

    @Autowired
    private CouponInfoService couponInfoService;

    //通过商品id集合, 查询每件商品对应的规则名称集合
    @PostMapping("inner/findActivity")
    public Map<Long, List<String>> findActivity(@RequestBody List<Long> skuIdList) {
        //调用service, 查询每件商品对应的规则名称集合, 并返回查到内容
        return activityInfoService.findActivity(skuIdList);
    }

    //根据skuID获取营销数据和优惠卷
    @GetMapping("inner/findActivityAndCoupon/{skuId}/{userId}")
    public Map<String, Object> findActivityAndCoupon(@PathVariable("skuId") Long skuId,
                                                     @PathVariable("userId") Long userId) {
        //调用service, 传入商品id和用户id, 查询营销数据和优惠卷, 结果返回
        return activityInfoService.findActivityAndCoupon(skuId, userId);
    }

    //获取购物车里面满足条件优惠卷和活动的信息
    @PostMapping("inner/findCartActivityAndCoupon/{userId}")
    public OrderConfirmVo findCartActivityAndCoupon(@RequestBody List<CartInfo> cartInfoList,
                                                    @PathVariable("userId") Long userId) {
        //调用service, 获取购物车里面满足条件优惠卷和活动的信息OrderConfirmVo对象, 并返回
        return activityInfoService.findCartActivityAndCoupon(cartInfoList, userId);
    }

    //获取购物车中商品对应的活动规则(CartInfoVo对象, 一个属性存规则, 一个属性存规则影响的商品;
    //有的商品没有活动规则)
    @PostMapping("inner/findCartActivityList")
    public List<CartInfoVo> findCartActivityList(@RequestBody List<CartInfo> cartInfoList) {
        //调用service, 获取购物车对应规则数据, 并返回
        return activityInfoService.findCartInfoVoList(cartInfoList);
    }

    //获取购物车使用的优惠券信息(封装能够优惠购物车商品skuId集合)
    @PostMapping("inner/findRangeSkuIdList/{couponId}")
    public CouponInfo findRangeSkuIdList(@RequestBody List<CartInfo> cartInfoList,
                                         @PathVariable("couponId") Long couponId) {
        //调用service, 获取当前优惠券的信息, 能够优惠当前购物车的商品集合, 结果返回
        return couponInfoService.findRangeSkuIdList(cartInfoList, couponId);
    }

    //更新优惠券使用状态
    @GetMapping("inner/updateCouponInfoUseStatus/{couponId}/{userId}/{orderId}")
    public Boolean updateCouponInfoUseStatus(@PathVariable("couponId") Long couponId,
                                             @PathVariable("userId") Long userId,
                                             @PathVariable("orderId") Long orderId) {
        //调用service, 更新优惠券状态, 操作结果返回
        return couponInfoService.updateCouponInfoUseStatus(couponId, userId, orderId);
    }
}
