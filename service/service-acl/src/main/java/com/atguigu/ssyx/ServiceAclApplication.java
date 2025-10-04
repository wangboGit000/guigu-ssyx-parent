package com.atguigu.ssyx;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

//该注解表示: 默认扫描该启动类所在的包, 及其包下的子包中的类。如果想扫描其他包, 可再配置@ComponentScan注解, 在其中配置扫描路径
@SpringBootApplication
@EnableDiscoveryClient//可使用nacos
public class ServiceAclApplication {

    public static void main(String[] args) {
        SpringApplication.run(ServiceAclApplication.class, args);
    }

}
