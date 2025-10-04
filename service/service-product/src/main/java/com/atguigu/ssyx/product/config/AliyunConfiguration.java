package com.atguigu.ssyx.product.config;

import com.aliyun.oss.OSS;
import com.aliyun.oss.OSSClientBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
//@EnableConfigurationProperties(AliyunProperties.class)//指定提供该配置类属性的那个类的class字节码
public class AliyunConfiguration {

    @Autowired
    private AliyunProperties aliyunProperties;

    //创建OSS阿里云对象, 这里交给ioc容器管理
    @Bean
    public OSS ossClient() {
        //创建OSSClient实例, 传入地域位置, 阿里云账号id和密钥; 并将创建好的OSS对象返回, 交给ioc管理
        return new OSSClientBuilder().build(aliyunProperties.getEndpoint(),
                aliyunProperties.getKeyid(),
                aliyunProperties.getKeysecret());
    }
}
