package com.atguigu.ssyx.payment.controller;

import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.payment.service.PaymentInfoService;
import com.atguigu.ssyx.payment.service.WeixinService;
import io.swagger.annotations.Api;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@Api(tags = "微信支付接口")
@RestController
@RequestMapping("/api/payment/weixin")
public class WeixinController {

    @Autowired
    private WeixinService weixinService;

    @Autowired
    private PaymentInfoService paymentInfoService;

    //调用微信支付, 生成预支付订单(未真正付款)
    @GetMapping("/createJsapi/{orderNo}")
    public Result<Map<String, String>> createJsapi(@PathVariable("orderNo") String orderNo) {
        //调用service, 生成预支付订单信息
        Map<String, String> map = weixinService.createJsapi(orderNo);

        //结果返回前端
        return Result.ok(map);
    }

    //查询订单支付状态
    @GetMapping("/queryPayStatus/{orderNo}")
    public Result<Boolean> queryPayStatus(@PathVariable("orderNo") String orderNo) {
        //调用微信支付系统接口查询订单支付状态(查询用户是否已经付钱)
        Map<String, String> resultMap = weixinService.queryPayStatus(orderNo);
        //如果查询结果是null, 返回订单支付失败信息
        if (resultMap == null) return Result.build(null, ResultCodeEnum.PAYMENT_FAIL);

        //如果不是支付成功, 则返回订单支付中信息
        if (!"SUCCESS".equals(resultMap.get("trade_state")))
            return Result.build(null, ResultCodeEnum.PAYMENT_WAITING);

        //如果返回结果是SUCCESS, 支付成功
        //获取订单标识
        String out_trade_no = resultMap.get("out_trade_no");
        //调用paymentInfoService, 修改支付记录表状态为已经支付
        paymentInfoService.paySuccess(out_trade_no, resultMap);

        //返回true
        return Result.ok(true);
    }
}
