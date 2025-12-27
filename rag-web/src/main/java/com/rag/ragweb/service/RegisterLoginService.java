package com.rag.ragweb.service;

import com.rag.ragweb.dto.LoginResponse;
import com.rag.ragweb.dto.LoginUser;
import com.rag.ragweb.dto.RegisterUserDto;

public interface RegisterLoginService {
    //注册功能
    RegisterUserDto register(RegisterUserDto user);

    //登录功能
    LoginResponse login(LoginUser user);

}
