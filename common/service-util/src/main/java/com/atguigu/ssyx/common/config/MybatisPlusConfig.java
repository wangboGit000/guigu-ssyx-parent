package com.atguigu.ssyx.common.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.autoconfigure.ConfigurationCustomizer;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@Configuration
@MapperScan("com.atguigu.ssyx.*.mapper")//指定扫描mapper类的位置, ioc容器同意进行扫描mapper, 之后定义mapper类的时候, 就不用每个标注@mapper注解了
@EnableTransactionManagement//开启事务使用(开启事务后, 可以在需要添加事务的方法上添加@Transactional注解即可生效事务)
public class MybatisPlusConfig {

    //配置mybatisPlus的分页插件(在mp的拦截器中配置)
    //这个分页插件配置完成后, 普通的mybatis也可使用
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(DbType.MYSQL));//创建分页插件, 并指定数据库类型
        return interceptor;
    }

    @Bean
    public ConfigurationCustomizer configurationCustomizer() {
        return configuration -> configuration.setUseDeprecatedExecutor(false);
    }
}
