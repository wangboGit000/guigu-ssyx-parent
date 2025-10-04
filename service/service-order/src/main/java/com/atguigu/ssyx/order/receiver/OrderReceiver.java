package com.atguigu.ssyx.order.receiver;

import com.atguigu.ssyx.mq.constant.MqConst;
import com.atguigu.ssyx.order.service.OrderInfoService;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;

@Component
public class OrderReceiver {

    @Autowired
    private OrderInfoService orderInfoService;

    //监听mq
    //当前的写法, 监听并且可以创建交换机和队列
    //绑定一个队列, 并指定接收的交换机和路由键(只有交换机和路由键都对应上, 才会走这里)
    @RabbitListener(bindings = @QueueBinding(
            //指定队列名称, 并设置durable = "true"持久化(持久化后, rabbitmq重启后, 队列依旧存在)
            value = @Queue(value = MqConst.QUEUE_ORDER_PAY, durable = "true"),
            //指定交换机名称
            exchange = @Exchange(value = MqConst.EXCHANGE_PAY_DIRECT),
            //指定路由键key, 匹配队列
            key = {MqConst.ROUTING_PAY_SUCCESS}
    ))
    public void orderPay(String orderNo,
                         Message message,
                         Channel channel) throws IOException {
        //如果传来的订单号orderNo不是空的, 调用orderInfoService, 更新订单状态, 扣减库存
        if (!StringUtils.isEmpty(orderNo)) orderInfoService.orderPay(orderNo);

        //手动确认ack, 将消息从队列删除(传入当前消息在消息队列的id, 设置false表示只处理当前消息)
        channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
    }
}
