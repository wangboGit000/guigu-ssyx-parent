package com.atguigu.ssyx.mq.config;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import javax.annotation.PostConstruct;

//生产者确认机制, 实现该配置功能还需要在ymal上配置交换机确认和队列确认, 才能生效
@Component
public class MQProducerAckConfig implements RabbitTemplate.ReturnCallback,RabbitTemplate.ConfirmCallback {

    @Autowired
    private RabbitTemplate rabbitTemplate;

    //@PostConstruct注解, 表示当前类MQProducerAckConfig被ioc容器创建时候, 将会执行一次当前方法
    @PostConstruct
    public void init(){
        //将当前类的设置保存到RabbitTemplate, 后续使用mq时候生效(不设置到RabbitTemplate, 那么当前配置类和mq没有关系)
        rabbitTemplate.setReturnCallback(this);
        rabbitTemplate.setConfirmCallback(this);
    }

    //消息发送到交换机上, 成功或失败都会走这里
    //三个参数: correlationData表示相关数据(实际没值), ack表示成功或失败, cause表示失败的原因
    @Override
    public void confirm(CorrelationData correlationData, boolean ack, String cause) {
        if(ack){
            System.out.println("消息成功发送到交换机");
        }else {
            System.out.println("消息未成功发送到交换机！"+cause);
        }
    }

    //消息发送到队列失败, 会走这里(使用延迟队列插件后, 不管成功或失败都会走这里)
    @Override
    public void returnedMessage(Message message, int replyCode, String replyText, String exchange, String routingKey) {
        System.out.println("消息主体: " + new String(message.getBody()));
        System.out.println("应答码: " + replyCode);
        System.out.println("描述：" + replyText);
        System.out.println("消息使用的交换器 exchange : " + exchange);
        System.out.println("消息使用的路由键 routing : " + routingKey);
    }
}
