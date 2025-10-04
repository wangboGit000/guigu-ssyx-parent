package com.atguigu.ssyx.product.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "aliyun")//这里的配置属性prefix表示绑定的yaml文件中指定的前缀(这个类要配置在Configuration中可生效)
public class AliyunProperties {

    private String endpoint;//阿里云存储桶的地域位置

    private String keyid;//阿里云Appid

    private String keysecret;//阿里云密钥

    private String bucketname;//阿里云存储桶的名字
}
