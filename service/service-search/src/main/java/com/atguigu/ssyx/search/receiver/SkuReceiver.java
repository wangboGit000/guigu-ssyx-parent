package com.atguigu.ssyx.search.receiver;

import com.atguigu.ssyx.mq.constant.MqConst;
import com.atguigu.ssyx.search.service.SkuService;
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
public class SkuReceiver {

    @Autowired
    private SkuService skuService;

    //监听上架商品
    //当前的写法, 监听并且可以创建交换机和队列
    //绑定一个队列, 并指定接收的交换机和路由键(只有交换机和路由键都对应上, 才会走这里)
    @RabbitListener(bindings = @QueueBinding(
            //指定队列名称, 并设置durable = "true"持久化(持久化后, rabbitmq重启后, 队列依旧存在)
            value = @Queue(value = MqConst.QUEUE_GOODS_UPPER, durable = "true"),
            //指定交换机名称
            exchange = @Exchange(value = MqConst.EXCHANGE_GOODS_DIRECT),
            //指定路由键key, 匹配队列
            key = {MqConst.ROUTING_GOODS_UPPER}
    ))
    public void upperSku(Long skuId, Message message, Channel channel) throws IOException {
        //如果传来的id不是空的, 调用service, 传入skuId订单号, 执行方法
        if (skuId != null) skuService.upperSku(skuId);

        //上架完成后, 手动确认ack, 将消息从队列删除(传入当前消息在消息队列的id, 设置false表示只处理当前消息)
        channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
    }

    //监听下架商品
    @RabbitListener(bindings = @QueueBinding(
            //指定队列名称, 并设置durable = "true"持久化(持久化后, rabbitmq重启后, 队列依旧存在)
            value = @Queue(value = MqConst.QUEUE_GOODS_LOWER, durable = "true"),
            //指定交换机名称
            exchange = @Exchange(value = MqConst.EXCHANGE_GOODS_DIRECT),
            //指定路由键key, 匹配队列
            key = {MqConst.ROUTING_GOODS_LOWER}
    ))
    public void lowerSku(Long skuId, Message message, Channel channel) throws IOException {
        //如果传来的id不是空的, 调用service, 传入skuId订单号, 执行方法
        if (skuId != null) skuService.lowerSku(skuId);

        //下架完成后, 手动确认ack, 将消息从队列删除(传入当前消息在消息队列的id, 设置false表示只处理当前消息)
        channel.basicAck(message.getMessageProperties().getDeliveryTag(), false);
    }
}
