package com.atguigu.ssyx.payment.service.impl;

import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.enums.PaymentStatus;
import com.atguigu.ssyx.enums.PaymentType;
import com.atguigu.ssyx.model.order.OrderInfo;
import com.atguigu.ssyx.model.order.PaymentInfo;
import com.atguigu.ssyx.mq.constant.MqConst;
import com.atguigu.ssyx.mq.service.RabbitService;
import com.atguigu.ssyx.order.client.OrderFeignClient;
import com.atguigu.ssyx.payment.mapper.PaymentInfoMappper;
import com.atguigu.ssyx.payment.service.PaymentInfoService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Date;
import java.util.Map;

@Service
public class PaymentInfoServiceImpl extends ServiceImpl<PaymentInfoMappper, PaymentInfo> implements PaymentInfoService {

    @Autowired
    private OrderFeignClient orderFeignClient;

    @Autowired
    private RabbitService rabbitService;

    //通过orderNo, 查询预支付订单
    @Override
    public PaymentInfo getPaymentInfoByOrderNo(String orderNo) {
        //调用mp, 通过订单号查询预支付订单, 结果返回
        return baseMapper.selectOne(new LambdaQueryWrapper<PaymentInfo>()
                .eq(PaymentInfo::getOrderNo, orderNo));
    }

    //生成预支付订单
    @Override
    public PaymentInfo savePaymentInfo(String orderNo) {
        //远程调用调用，根据orderNo查询订单信息
        OrderInfo orderInfo = orderFeignClient.getOrderInfo(orderNo);
        //查不到订单信息, 抛出自定义异常
        if (orderInfo == null) throw new SsyxException(ResultCodeEnum.DATA_ERROR);

        //创建PaymentInfo预支付订单对象, 并封装预支付订单信息
        PaymentInfo paymentInfo = new PaymentInfo();
        paymentInfo.setCreateTime(new Date());
        paymentInfo.setOrderId(orderInfo.getId());
        paymentInfo.setPaymentType(PaymentType.WEIXIN);
        paymentInfo.setUserId(orderInfo.getUserId());
        paymentInfo.setOrderNo(orderInfo.getOrderNo());
        paymentInfo.setPaymentStatus(PaymentStatus.UNPAID);
        //设置并封装订单描述
        String subject = "userID:" + orderInfo.getUserId() + "下订单";
        paymentInfo.setSubject(subject);
        //测试, 这里设置支付金额未1分钱(正常应该: orderInfo.getTotalAmount())
        paymentInfo.setTotalAmount(new BigDecimal("0.01"));

        //调用mp, 将预支付订单插入数据库
        baseMapper.insert(paymentInfo);

        //返回预支付订单信息
        return paymentInfo;
    }

    //支付成功，修改支付记录表状态为已经支付
    @Override
    public void paySuccess(String orderNo, Map<String, String> resultMap) {
        //调用mp, 查询订单信息
        PaymentInfo paymentInfo = baseMapper.selectOne(
                new LambdaQueryWrapper<PaymentInfo>()
                        .eq(PaymentInfo::getOrderNo, orderNo)
        );
        //如果支付订单信息不是支付中, 说明订单信息已经更新完, 直接结束方法
        if (paymentInfo.getPaymentStatus() != PaymentStatus.UNPAID) return;

        //如果支付订单信息是未支付状态, 设置paymentInfo属性
        paymentInfo.setPaymentStatus(PaymentStatus.PAID);
        paymentInfo.setTradeNo(resultMap.get("transaction_id"));
        paymentInfo.setCallbackContent(resultMap.toString());
        //调用mp, 更新支付订单信息
        baseMapper.updateById(paymentInfo);

        //发送mq, 传入交换机, 路由key和订单号, 修改订单记录已经支付，库存扣减
        rabbitService.sendMessage(MqConst.EXCHANGE_PAY_DIRECT,
                MqConst.ROUTING_PAY_SUCCESS, orderNo);
    }
}
