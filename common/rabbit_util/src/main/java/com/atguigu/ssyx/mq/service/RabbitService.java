package com.atguigu.ssyx.mq.service;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class RabbitService {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    //发送消息
    public boolean sendMessage(String exchange, //指定要将消息发送的交换机的名字
                               String routingKey, //指定路由键, 用于确定消息如何从交换机到队列(匹配消息发送的队列)
                               Object message //指定要发送消息的内容
    ) {
        rabbitTemplate.convertAndSend(exchange, routingKey, message);
        return true;
    }
}
