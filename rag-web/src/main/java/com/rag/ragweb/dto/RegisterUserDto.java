package com.rag.ragweb.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterUserDto {

    @NotBlank(message = "用户名不能为空")
    @Size(max = 25, message = "用户名最大长度为25")
    private String username;

    @NotBlank(message = "手机号不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式错误")
    private String phone;

    @NotBlank(message = "邮箱不能为空")
    @Pattern(regexp = "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\\\.[a-zA-Z]{2,}$", message = "邮箱格式错误")
    private String email;

    @NotBlank(message = "真实姓名不能为空")
    @Size(max = 50, message = "真实姓名最大长度为50")
    private String name;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, message = "密码至少6位")
    @Pattern(
            regexp = "^(?=.*[0-9])(?=.*[a-zA-Z]).+$",
            message = "密码必须包含数字和字母"
    )
    private String password;
}
