package com.rag.ragweb.interceptor;

import com.itheima.ragcommon.ThreadLocal.UserData;
import com.itheima.ragcommon.constants.RagReturnCode;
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
    private static final String LOGIN_URI = "/login";
    private static final String REGISTER_URI = "/register";
    private static final String CLAIMS_USERNAME = "username";
    private static final String CLAIMS_NAME = "name";
    private static final String CLAIMS_PHONE = "phone";
    private static final String CLAIMS_UUID = "uuid";
    private static final String TIP_NO_TOKEN = "未登录，请先进行登录再执行此操作";
    private static final String TIP_JWT_EXPIRED = "jwt令牌过期，请重新登录";
    private static final String TIP_JWT_INVALID = "jwt令牌无效，请重新登录";
    private static final String TIP_JWT_VERIFY_FAIL = "jwt令牌验证失败";
    private static final String RESPONSE_CHARSET = "UTF-8";
    private static final String RESPONSE_CONTENT_TYPE = "text/plain;charset=UTF-8";

    @Autowired
    private JwtUtils jwtUtils;
    @Autowired
    private RegisterLoginRepository registerLoginRepository;


    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws IOException {
        String requestURI = request.getRequestURI();
        if (requestURI.contains(LOGIN_URI) || requestURI.contains(REGISTER_URI)) {
            log.info("进入login，放行");
            return true;
        }
        String token = request.getHeader("token");
        log.info("获取到的token{}", token);
        //token为空时
        if (token == null || token.isEmpty()) {
            response.setStatus(RagReturnCode.AUTH_ERROR.getCode());
            response.getWriter().write(TIP_NO_TOKEN);
            return false;
        }
        //token不为空，解析token来验证
        try {
            Claims claims = jwtUtils.parseJwt(token);
            String userName = claims.get(CLAIMS_USERNAME, String.class);
            String name = claims.get(CLAIMS_NAME, String.class);
            String phone = claims.get(CLAIMS_PHONE, String.class);
            String uuidStr = claims.get(CLAIMS_UUID, String.class);
            UUID uuid = UUID.fromString(uuidStr);
            request.setAttribute(CLAIMS_USERNAME, userName);
            request.setAttribute(CLAIMS_NAME, name);
            request.setAttribute(CLAIMS_PHONE, phone);
            request.setAttribute(CLAIMS_UUID, uuid);
            Optional<User> entityUser = registerLoginRepository.findByUserUUID(uuid);
            //把从数据库查询到的用户信息通过threadlocal存储
            entityUser.ifPresent(UserData::setUserData);
        } catch (ExpiredJwtException e) {
            setErrorResponse(response, RagReturnCode.AUTH_ERROR.getCode(), TIP_JWT_EXPIRED);
            return false;
        } catch (io.jsonwebtoken.security.SignatureException e) {  // 使用JJWT的SignatureException
            // 签名验证失败
            setErrorResponse(response, RagReturnCode.AUTH_ERROR.getCode(), TIP_JWT_INVALID);
            return false;
        } catch (Exception e) {
            // 其他异常
            setErrorResponse(response, RagReturnCode.AUTH_ERROR.getCode(), TIP_JWT_VERIFY_FAIL);
            return false;
        }
        return true;
    }

    //设置response响应
    private void setErrorResponse(HttpServletResponse response, Integer status, String message) throws IOException {
        //设置response的编码格式，不设置会乱码
        response.setCharacterEncoding(RESPONSE_CHARSET);
        // 告诉客户端响应的内容类型和编码
        response.setContentType(RESPONSE_CONTENT_TYPE);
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

