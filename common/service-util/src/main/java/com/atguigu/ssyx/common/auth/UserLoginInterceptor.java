package com.atguigu.ssyx.common.auth;

import com.atguigu.ssyx.common.constant.RedisConst;
import com.atguigu.ssyx.common.exception.SsyxException;
import com.atguigu.ssyx.common.result.ResultCodeEnum;
import com.atguigu.ssyx.common.utils.JwtHelper;
import com.atguigu.ssyx.vo.user.UserLoginVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

//拦截器
@Component
public class UserLoginInterceptor implements HandlerInterceptor {

    @Autowired
    private RedisTemplate redisTemplate;

    //前拦截器
    @Override
    public boolean preHandle(HttpServletRequest request,
                             HttpServletResponse response,
                             Object handler) throws Exception {
        try {
            //获取前端传来的token
            String token = request.getHeader("token");
            //获取不到抛出异常
            if (token == null) throw new SsyxException(ResultCodeEnum.PERMISSION);

            //解析token, 获取载荷部分的userId
            Long userId = JwtHelper.getUserId(token);
            //通过userId, 获取redis库中当前用户信息vo对象
            UserLoginVo userLoginVo = (UserLoginVo) redisTemplate.opsForValue()
                    .get(RedisConst.USER_LOGIN_KEY_PREFIX + userId);

            //获取不到抛出异常
            if (userLoginVo == null) throw new SsyxException(ResultCodeEnum.PERMISSION);
            //将获取数据放到ThreadLocal里面
            AuthContextHolder.setUserId(userLoginVo.getUserId());
            AuthContextHolder.setWareId(userLoginVo.getWareId());
            AuthContextHolder.setUserLoginVo(userLoginVo);

            //放行
            return true;
        } catch (Exception e) {
            //将响应状态码改成401
            //response.setStatus(401);
            //拦截异常, 则不放行(token过期或错误)
            //放行
            return true;
        }
    }

    //页面渲染完成拦截器
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        //每次页面渲染完, 清除ThreadLocalUtil
        AuthContextHolder.clear();
    }
}
