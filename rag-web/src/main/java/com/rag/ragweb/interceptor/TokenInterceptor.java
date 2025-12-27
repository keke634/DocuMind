package com.rag.ragweb.interceptor;

import com.itheima.ragcommon.ThreadLocal.UserData;
import com.itheima.ragcommon.pojo.User;
import com.itheima.ragcommon.utils.JwtUtils;
import com.rag.ragweb.repository.RegisterLoginRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

@Component
@Slf4j
public class TokenInterceptor implements HandlerInterceptor {
    @Autowired
    private JwtUtils jwtUtils;
    @Autowired
    private RegisterLoginRepository registerLoginRepository;


    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String requestURI = request.getRequestURI();
        if (requestURI.contains("/login") || requestURI.contains("/register")) {
            log.info("进入login，放行");
            return true;
        }
        String token = request.getHeader("token");
        log.info("获取到的token{}", token);
        //token为空时
        if (token == null || token.isEmpty()) {
            response.setStatus(401);
            response.getWriter().write("未登录，请先进行登录再执行此操作");
            return false;
        }
        //token不为空，解析token来验证
        try {
            Claims claims = jwtUtils.parseJwt(token);
            String userName = claims.get("username", String.class);
            String name = claims.get("name", String.class);
            String phone = claims.get("phone", String.class);
            String uuidStr = claims.get("uuid", String.class);
            UUID uuid = UUID.fromString(uuidStr);
            request.setAttribute("username", userName);
            request.setAttribute("name", name);
            request.setAttribute("phone", phone);
            request.setAttribute("uuid", uuid);
            Optional<User> entityUser = registerLoginRepository.findByUserUUID(uuid);
            //把从数据库查询到的用户信息通过threadlocal存储
            entityUser.ifPresent(UserData::setUserData);
        } catch (ExpiredJwtException e) {
            setErrorResponse(response, 401, "jwt令牌过期，请重新登录");
            return false;
        } catch (io.jsonwebtoken.security.SignatureException e) {  // 使用JJWT的SignatureException
            // 签名验证失败
            setErrorResponse(response, 401, "jwt令牌无效，请重新登录");
            return false;
        } catch (Exception e) {
            // 其他异常
            setErrorResponse(response, 401, "jwt令牌验证失败");
            return false;
        }
        return true;
    }

    //设置response响应
    private void setErrorResponse(HttpServletResponse response, Integer status, String message) throws IOException {
        //设置response的编码格式，不设置会乱码
        response.setCharacterEncoding("UTF-8");
        // 告诉客户端响应的内容类型和编码
        response.setContentType("text/plain;charset=UTF-8");
        response.setStatus(status);
        response.getWriter().write(message);
        //getWriter()方法是调用输出流，输出流中，我们返回的内容是不会直接发给客户端的，
        // 而是在缓冲区存着，flush（）就是刷新缓冲区，刷新了，信息就发给客户端了，
        // 所以这个是让信息按时发给客户端的
        response.getWriter().flush();
        //释放流资源
        response.getWriter().close();
    }

    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, @Nullable Exception ex) throws Exception {
        //请求执行结束后释放Threadlocal
        UserData.cleanUserDate();
    }


}

