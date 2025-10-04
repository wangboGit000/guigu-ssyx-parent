package com.atguigu.ssyx.order.api;

import com.atguigu.ssyx.model.order.OrderInfo;
import com.atguigu.ssyx.order.service.OrderInfoService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * <p>
 * 订单 前端控制器
 * </p>
 *
 * @author atguigu
 * @since 2023-04-18
 */
@RestController
@RequestMapping(value = "/api/order")
public class OrderApiController {

    @Autowired
    private OrderInfoService orderInfoService;

    //根据orderNo查询订单信息
    @GetMapping("inner/getOrderInfo/{orderNo}")
    public OrderInfo getOrderInfo(@PathVariable("orderNo") String orderNo) {
        //调用service, 查询订单信息, 结果返回
        return orderInfoService.getOrderInfoByOrderNo(orderNo);
    }
}

