package com.itheima.ragcommon.exception;


import com.itheima.ragcommon.Result;
import com.itheima.ragcommon.constants.RagReturnCode;
import com.itheima.ragcommon.exceptionals.UnauthorizedException;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.util.PSQLException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

//全局异常处理类
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(PSQLException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR) // 基础状态码，内部区分场景
    public Result<Void> handlePSQLException(PSQLException e) {
        String errorMsg = e.getMessage();
        log.error("PostgreSQL异常:{}", errorMsg);

        // 场景1：向量格式错误（Vector contents must start with "["）→ 返回参数错误
        if (errorMsg.contains("Vector contents must start with [")) {
            return Result.fail(RagReturnCode.PARAMS_ERROR, "向量格式错误：必须以[开头");
        }

        // 场景2：查询没有传回任何结果 → 返回「成功但空数据」（适配你的Result，返回code=成功，data=null）
        if (errorMsg.contains("查询没有传回任何结果")) {
            // 注意：这里要返回Result.success()，而非fail，前端拿到成功状态+空数据
            return Result.success();
        }

        // 场景3：其他PostgreSQL异常（如连接错、语法错）→ 返回服务器错误
        return Result.fail(RagReturnCode.FAIL, "数据库异常：" + errorMsg);
    }


    //MethodArgumentNotValidException异常
    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleValidationException(MethodArgumentNotValidException e) {
        log.error("参数异常:{}", e.getMessage());
        return Result.fail(RagReturnCode.PARAMS_ERROR, e.getMessage());
    }

    //IllegalArgumentException的参数异常
    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Result<Void> handleIllegalArgumentException(IllegalArgumentException e) {
        log.error("参数异常:{}", e.getMessage());
        return Result.fail(RagReturnCode.PARAMS_ERROR, e.getMessage());
    }

    //自定义异常
    @ExceptionHandler(UnauthorizedException.class)
    public Result<Void> UnauthorizedException(UnauthorizedException e) {
        return Result.fail(e.getCode(), e.getMessage());
    }


    //其它异常
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleException(Exception e) {
        log.error("服务器异常:{}", e.getMessage());
        return Result.fail(RagReturnCode.FAIL);
    }
}
