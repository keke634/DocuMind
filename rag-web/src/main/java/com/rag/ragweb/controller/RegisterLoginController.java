package com.rag.ragweb.controller;


import com.itheima.ragcommon.Result;
import com.rag.ragweb.dto.LoginResponse;
import com.rag.ragweb.dto.LoginUser;
import com.rag.ragweb.dto.RegisterUserDto;
import com.rag.ragweb.service.RegisterLoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/rag")
public class RegisterLoginController {
    @Autowired
    private RegisterLoginService registerLoginService;


    @PostMapping("/register")
    public Result<RegisterUserDto> register(@RequestBody RegisterUserDto user) {
        RegisterUserDto returnUser = registerLoginService.register(user);
        return Result.success(returnUser);
    }

    @PostMapping("/login")
    public Result<LoginResponse> Login(@RequestBody LoginUser user) {
        LoginResponse loginResponse = registerLoginService.login(user);
        return Result.success(loginResponse);
    }
}
