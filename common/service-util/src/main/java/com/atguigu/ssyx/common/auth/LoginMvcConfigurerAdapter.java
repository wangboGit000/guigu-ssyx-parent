package com.atguigu.ssyx.common.auth;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

//拦截器配置
@Configuration
public class LoginMvcConfigurerAdapter implements WebMvcConfigurer {

    @Autowired
    private UserLoginInterceptor userLoginInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        //添加拦截器, 并指定拦截和不拦截的路径
        registry.addInterceptor(userLoginInterceptor)
                .addPathPatterns("/api/**")
                .excludePathPatterns("/api/user/weixin/wxLogin/*")
                .excludePathPatterns("api/product/attr/inner/**");
        //.excludePathPatterns("/api/**/inner/**");
    }
}
