package com.atguigu.ssyx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;

//该注解表示: 默认扫描该启动类所在的包, 及其包下的子包中的类。如果想扫描其他包, 可再配置@ComponentScan注解, 在其中配置扫描路径
//exclude = DataSourceAutoConfiguration.class表示, 不连接mysql(不使用mysql和mybatis-plus的数据源)
@SpringBootApplication(exclude = DataSourceAutoConfiguration.class)
@EnableDiscoveryClient
@EnableFeignClients//存在这个注解, 就可以使用@FeignClient, 进行远程调用; 程序启动后会扫描所有@FeignClient的类, 将这些类注入到ioc容器
public class ServiceSearchApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServiceSearchApplication.class, args);
    }
}
