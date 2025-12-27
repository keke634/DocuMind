package com.itheima.ragcommon;


import com.itheima.ragcommon.constants.RagReturnCode;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

//return格式
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Result<T> {
    private Integer code;
    private String message;
    private T data;

    //成功时(需要返回参数)
    public static <T> Result<T> success(T data) {
        return new Result<T>(
                RagReturnCode.SUCCESS.getCode(),
                RagReturnCode.SUCCESS.getMessage(),
                data
        );
    }

    //成功时(不需要返回参数)
    public static <T> Result<T> success() {
        return new Result<T>(
                RagReturnCode.SUCCESS.getCode(),
                RagReturnCode.SUCCESS.getMessage(),
                null
        );
    }

    //失败时,返回自定义信息
    public static <T> Result<T> fail(RagReturnCode ragReturnCode, String errorMsg) {
        return new Result<T>(
                ragReturnCode.getCode(),
                errorMsg,
                null
        );
    }

    //失败时,返回默认信息
    public static <T> Result<T> fail(RagReturnCode ragReturnCode) {
        return new Result<T>(
                ragReturnCode.getCode(),
                ragReturnCode.getMessage(),
                null
        );
    }
}
