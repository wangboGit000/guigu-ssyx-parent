package com.atguigu.ssyx.common.auth;

import feign.RequestInterceptor;
import feign.RequestTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import javax.servlet.http.HttpServletRequest;

/**
 * Feign请求拦截器：用于在微服务间调用时自动传递Token
 */
@Component
public class FeignTokenRequestInterceptor implements RequestInterceptor {

    @Override
    public void apply(RequestTemplate template) {
        // 1. 从当前请求的上下文中获取HttpServletRequest对象
        ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();

        if (attributes != null) {
            HttpServletRequest request = attributes.getRequest();
            // 2. 获取原始请求头中的token（key要和你拦截器里检查的保持一致）
            String token = request.getHeader("token");

            // 3. 如果token存在，就将其添加到Feign请求的Header中
            if (token != null) {
                template.header("token", token); // 传递给下游服务
            }
        }
        // 如果不在Web请求上下文（如定时任务中调用Feign），则attributes为null，无需处理
    }
}