package com.atguigu.ssyx.order.controller;

import com.atguigu.ssyx.common.auth.AuthContextHolder;
import com.atguigu.ssyx.common.result.Result;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.model.order.OrderInfo;
import com.atguigu.ssyx.order.service.OrderInfoService;
import com.atguigu.ssyx.vo.order.OrderConfirmVo;
import com.atguigu.ssyx.vo.order.OrderSubmitVo;
import com.atguigu.ssyx.vo.order.OrderUserQueryVo;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.Date;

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
public class OrderInfoController {

    @Autowired
    private OrderInfoService orderInfoService;

    @ApiOperation("确认订单")
    @GetMapping("auth/confirmOrder")
    public Result<OrderConfirmVo> confirm() {
        //从threadLocal中, 获取当前用户id
        Long userId = AuthContextHolder.getUserId();
        //调用service, 传入当前用户id, 封装订单信息
        OrderConfirmVo orderConfirmVo = orderInfoService.confirmOrder(userId);

        //将订单信息返回
        return Result.ok(orderConfirmVo);
    }

    @ApiOperation("生成订单")
    @PostMapping("auth/submitOrder")
    public Result<Long> submitOrder(@RequestBody OrderSubmitVo orderParamVo) {
        //从threadLocal中, 获取当前用户id, 并设置到orderParamVo里
        orderParamVo.setUserId(AuthContextHolder.getUserId());
        //调用service, 传入orderParamVo订单信息, 生成订单, 返回订单id
        Long orderId = orderInfoService.submitOrder(orderParamVo);

        //订单id返回前端
        return Result.ok(orderId);
    }

    @ApiOperation("分页查询当前用户订单")
    @GetMapping("auth/findUserOrderPage/{page}/{limit}")
    public Result<IPage<OrderInfo>> findUserOrderPage(
            @ApiParam(name = "page", value = "当前页码", required = true)
            @PathVariable Long page,
            @ApiParam(name = "limit", value = "每页记录数", required = true)
            @PathVariable Long limit,
            @ApiParam(name = "orderVo", value = "查询对象", required = false)
                    OrderUserQueryVo orderUserQueryVo) {
        //从threadLocal获取当前用户id, 并放入vo对象中
        orderUserQueryVo.setUserId(AuthContextHolder.getUserId());

        //创建Page, 分页条件对象, 传入当前页码和每页条数
        Page<OrderInfo> pageParam = new Page<>(page, limit);
        //调用service, 分页查询订单, 返回IPage对象
        IPage<OrderInfo> pageModel = orderInfoService.getOrderInfoByUserIdPage(pageParam, orderUserQueryVo);

        //查询结果返回
        return Result.ok(pageModel);
    }

    @ApiOperation(value = "查询支付状态")
    @GetMapping("/queryPayStatus/{orderNo}")
    public Result queryPayStatus(
            @ApiParam(name = "orderNo", value = "订单No", required = true)
            @PathVariable("orderNo") String orderNo) {
        System.out.println(new Date().toLocaleString());
        for (int i = 0; i <= 3; i++) {
            if (i == 3) {
                return Result.ok(ResultCodeEnum.SUCCESS);
            }
        }
        return Result.ok(ResultCodeEnum.URL_ENCODE_ERROR);
    }

    @ApiOperation("获取订单详情")
    @GetMapping("auth/getOrderInfoById/{orderId}")
    public Result<OrderInfo> getOrderInfoById(@PathVariable("orderId") Long orderId) {
        //调用service, 通过订单id, 获取订单信息信息
        OrderInfo orderInfo = orderInfoService.getOrderInfoById(orderId);

        //结果返回前端
        return Result.ok(orderInfo);
    }
}

