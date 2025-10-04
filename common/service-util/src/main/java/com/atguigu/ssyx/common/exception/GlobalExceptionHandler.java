package com.atguigu.ssyx.common.exception;

import com.atguigu.ssyx.common.result.Result;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

//AOP 面向切面
@ControllerAdvice
public class GlobalExceptionHandler {

    //全局异常处理器
    @ExceptionHandler(Exception.class)
    @ResponseBody//这个方法将返回json给前端
    public Result error(Exception e) {
        //将异常打印在控制台
        e.printStackTrace();
        //直接告知前端出现异常错误
        return Result.fail();
    }

    //全局异常处理器, 这里当出现SsyxException异常, 则走这个方法(虽然上面的也包括这个异常, 但会可精确的捕捉, 就只会走这里了)
    @ExceptionHandler(SsyxException.class)
    @ResponseBody//这个方法将返回json给前端
    public Result error(SsyxException e) {
        //将异常打印在控制台
        e.printStackTrace();
        //将捕获异常的状态码和异常信息返回前端
        return Result.fail(e.getCode(), e.getMessage());
    }
}
