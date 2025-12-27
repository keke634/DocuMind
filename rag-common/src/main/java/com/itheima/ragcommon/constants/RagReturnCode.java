package com.itheima.ragcommon.constants;

//错误码枚举

public enum RagReturnCode {
    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),
    PARAMS_ERROR(400, "参数错误"),
    NOT_FOUND(404, "资源不存在"),
    AUTH_ERROR(401, "认证失败"),
    FORBIDDEN(403, "禁止访问"),
    NOT_LOGIN(402, "未登录"),
    NOT_AUTH(403, "未授权"),
    NOT_SUPPORT(405, "不支持的请求方法"),
    NOT_ACCEPT(406, "不支持的媒体类型");

    private final int code;
    private final String message;

    RagReturnCode(int code, String message) {
        this.code = code;
        this.message = message;
    }

    public int getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }
}
