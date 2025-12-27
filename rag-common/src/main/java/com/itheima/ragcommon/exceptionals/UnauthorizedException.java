package com.itheima.ragcommon.exceptionals;


import com.itheima.ragcommon.constants.RagReturnCode;
import lombok.Getter;

//自定义的异常
@Getter
public class UnauthorizedException extends RuntimeException {
    private RagReturnCode code;
    private String message;

    public UnauthorizedException(String message) {
        this.code = RagReturnCode.AUTH_ERROR;//如果只传入message,那状态码默认401
        this.message = message;
    }

    public UnauthorizedException(RagReturnCode code, String message) {
        this.code = code;//如果只传入message,那状态码默认401
        this.message = message;
    }
}
