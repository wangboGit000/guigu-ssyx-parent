package com.atguigu.ssyx.cart.receiver;

import com.atguigu.ssyx.cart.service.CartInfoService;
import com.atguigu.ssyx.mq.constant.MqConst;
import com.rabbitmq.client.Channel;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.Exchange;
import org.springframework.amqp.rabbit.annotation.Queue;
import org.springframework.amqp.rabbit.annotation.QueueBinding;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class CartReceiver {

    @Autowired
    private CartInfoService cartInfoService;

    //监听mq
    @RabbitListener(bindings = @QueueBinding(
            //指定交换机名称
            exchange = @Exchange(value = MqConst.EXCHANGE_ORDER_DIRECT),
            //指定队列名称, 并设置durable = "true"持久化(持久化后, rabbitmq重启后, 队列依旧存在)
            value = @Queue(value = MqConst.QUEUE_DELETE_CART, durable = "true"),
            //指定路由键key, 匹配队列
            key = {MqConst.ROUTING_DELETE_CART}
    ))
    public void deleteCart(Long userId, Message message, Channel channel) throws IOException {
        //如果传来的用户id不为空, 调用service, 传入用户userId, 执行方法
        if (userId != null) cartInfoService.deleteCartChecked(userId);

        //手动确认ack, 将消息从队列删除(传入当前消息在消息队列的id, 设置false表示只处理当前消息)
        channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
    }
}
