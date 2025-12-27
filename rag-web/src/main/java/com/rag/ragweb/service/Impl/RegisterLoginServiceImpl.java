package com.rag.ragweb.service.Impl;

import com.itheima.ragcommon.pojo.User;
import com.itheima.ragcommon.utils.JwtUtils;
import com.rag.ragweb.dto.LoginResponse;
import com.rag.ragweb.dto.LoginUser;
import com.rag.ragweb.dto.RegisterUserDto;
import com.rag.ragweb.repository.RegisterLoginRepository;
import com.rag.ragweb.service.RegisterLoginService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Pattern;

@Service
public class RegisterLoginServiceImpl implements RegisterLoginService {
    private static final Pattern PHONE_FORMAT = java.util.regex.Pattern.compile("^1[3-9]\\d{9}$");
    private static final Pattern EMAIL_FORMAT = java.util.regex.Pattern.compile("^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
    @Autowired
    private RegisterLoginRepository registerRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtUtils jwtUtils;


    //创建实体类对象
    public User setEntityUser(RegisterUserDto userDto) {
        String encoderPassword = passwordEncoder.encode(userDto.getPassword());
        User entityUser = new User();
        entityUser.setName(userDto.getName());
        entityUser.setUserName(userDto.getUsername());
        entityUser.setPassword(encoderPassword);
        entityUser.setPhone(userDto.getPhone());
        entityUser.setEmail(userDto.getEmail());
        entityUser.setCreateTime(LocalDateTime.now());
        entityUser.setUpdateTime(LocalDateTime.now());
        return entityUser;
    }

    //判断账号是phone还是username还是email,然后调用对应的repository方法
    public String accountType(String account) {
        if (PHONE_FORMAT.matcher(account).matches()) {
            return "phone";
        } else if (EMAIL_FORMAT.matcher(account).matches()) {
            return "email";
        } else {
            return "username";
        }
    }

    //判断注册对应信息是否已经存在
    @Transactional
    @Override
    public RegisterUserDto register(RegisterUserDto userDto) {
        User entityUser = setEntityUser(userDto);
        if (registerRepository.existsByUserName(userDto.getUsername())) {
            throw new IllegalArgumentException("用户名已存在");
        }
        if (registerRepository.existsByPhone(userDto.getPhone())) {
            throw new IllegalArgumentException("手机号已被注册");
        }
        if (registerRepository.existsByEmail(userDto.getEmail())) {
            throw new IllegalArgumentException("邮箱已被注册");
        }
        registerRepository.save(entityUser);
        userDto.setPassword(entityUser.getPassword());
        return userDto;
    }

    @Override
    public LoginResponse login(LoginUser user) {
        String account = user.getAccount();
        String accountType = accountType(account);
        Optional<User> optionalUser = Optional.empty();
        if (accountType.equals("phone")) {
            optionalUser = registerRepository.findByPhone(account);
        } else if (accountType.equals("email")) {
            optionalUser = registerRepository.findByEmail(account);
        } else {
            optionalUser = registerRepository.findByUserName(account);
        }
        if (optionalUser.isPresent()) {
            User entityUser = optionalUser.get();
            //设置jwt的载荷信息
            Map<String, Object> claims = new HashMap<>();
            claims.put("username", entityUser.getUserName());
            claims.put("name", entityUser.getName());
            claims.put("phone", entityUser.getPhone());
            claims.put("uuid", entityUser.getUserUUID());
            //生成token
            String token = jwtUtils.generateToken(claims);
            //设置LoginResponse对象用于返回给controller
            LoginResponse loginResponse = new LoginResponse();
            loginResponse.setName(entityUser.getName());
            loginResponse.setLoginTime(LocalDateTime.now());
            loginResponse.setUsername(entityUser.getUserName());
            loginResponse.setEmail(entityUser.getEmail());
            loginResponse.setPhone(entityUser.getPhone());
            loginResponse.setToken(token);
            loginResponse.setUserUUID(entityUser.getUserUUID());
            return loginResponse;
        }
        throw new IllegalArgumentException("用户名或密码错误");
    }
}
