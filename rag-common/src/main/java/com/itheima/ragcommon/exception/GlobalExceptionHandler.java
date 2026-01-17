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

import java.io.IOException;

//全局异常处理类
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final String PSQL_EXCEPTION_FORMAT_ERROR = "Vector contents must start with [";
    private static final String PSQL_EXCEPTION_FORMAT_ERROR_CHINES = "向量格式错误：必须以[开头";
    private static final String PSQL_ERROR_QUERY_NO_RESULT = "无返回值";
    private static final String PSQL_EXCEPTION = "数据库异常,请联系管理员";

    @ExceptionHandler(PSQLException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR) // 基础状态码，内部区分场景
    public Result<Void> handlePSQLException(PSQLException e) {
        String errorMsg = e.getMessage();
        log.error("PostgreSQL异常:{}", errorMsg);

        // 场景1：向量格式错误（Vector contents must start with "["）→ 返回参数错误
        if (errorMsg.contains(PSQL_EXCEPTION_FORMAT_ERROR)) {
            return Result.fail(RagReturnCode.PARAMS_ERROR, PSQL_EXCEPTION_FORMAT_ERROR_CHINES);
        }

        // 场景2：查询没有传回任何结果 → 返回「成功但空数据」
        if (errorMsg.contains(PSQL_ERROR_QUERY_NO_RESULT)) {
            // 注意：这里要返回Result.success()，而非fail，前端拿到成功状态+空数据
            return Result.success();
        }

        // 场景3：其他PostgreSQL异常（如连接错、语法错） 返回服务器错误
        return Result.fail(RagReturnCode.FAIL, PSQL_EXCEPTION);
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

    //IO异常(文件读取失败，文件写入失败)
    @ExceptionHandler(IOException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public Result<Void> handleIOException(IOException e) {
        log.error("文件读取或写入出现异常:{}", e.getMessage());
        return Result.fail(RagReturnCode.FAIL, e.getMessage());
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
        log.error("服务器异常:{}", e.getMessage(), e);
        return Result.fail(RagReturnCode.FAIL, e.getMessage());
    }
}
