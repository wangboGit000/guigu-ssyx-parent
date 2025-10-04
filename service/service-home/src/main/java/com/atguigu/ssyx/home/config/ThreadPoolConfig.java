package com.atguigu.ssyx.home.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

//自定义线程池
@Configuration
public class ThreadPoolConfig {

    //创建自定义线程池, 并交给ioc管理
    @Bean
    public ThreadPoolExecutor threadPoolExecutor() {
        return new ThreadPoolExecutor(
                2, //核心线程数
                5, //最大线程数
                2, //空闲时间的值
                TimeUnit.SECONDS, //空闲时间的单位
                new ArrayBlockingQueue<>(3), //指定阻塞最队列大小
                Executors.defaultThreadFactory(), //线程工厂
                new ThreadPoolExecutor.AbortPolicy() //拒绝策略(线程任务满了, 无法执行新线程任务, 走拒绝策略); 这里拒绝策略是默认策略
        );
    }
}
