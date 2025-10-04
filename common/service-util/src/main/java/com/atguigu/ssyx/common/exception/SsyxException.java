package com.atguigu.ssyx.common.exception;

import com.atguigu.ssyx.common.result.ResultCodeEnum;
import lombok.Data;

@Data
public class SsyxException extends RuntimeException{

    private Integer code;

    //状态码和异常信息内容
    public SsyxException(Integer code, String message) {
        super(message);
        this.code = code;
    }

    //方法重载, 创建异常对象是ResultCodeEnum参数, 则走这里
    public SsyxException(ResultCodeEnum resultCodeEnum) {
        super(resultCodeEnum.getMessage());
        this.code = resultCodeEnum.getCode();
    }
}
