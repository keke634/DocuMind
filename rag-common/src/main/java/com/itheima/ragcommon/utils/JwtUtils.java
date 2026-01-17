package com.itheima.ragcommon.utils;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Map;

@Component
public class JwtUtils {

    private final String secret;
    private final SecretKey key;
    @Value("${spring.jwt.expiration}")
    private Long EXPIRATION_TIME;//24小时


    //构造器，其实就是类的有参构造,因为这个是bean，
    // bean创建的时候默认不会给里面的属性赋值，但这里需要secret有值才能创建jwt令牌，
    // 而构造器就会在创建对象的时候给里面的变量赋值
    public JwtUtils(@Value("${spring.jwt.secret}") String secret) {
        this.secret = secret;
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    //生成jwt令牌
    public String generateToken(Map<String, Object> claims) {
        return Jwts.builder()
                //把用户信息放到令牌中
                .claims(claims)
                //令牌签发时间
                .issuedAt(new Date())
                //令牌过期时间
                .expiration(new Date(System.currentTimeMillis() + EXPIRATION_TIME))
                //设置jwt密钥
                .signWith(key, Jwts.SIG.HS384)
                //生成最终令牌
                .compact();
    }

    //解析jwt令牌
    public Claims parseJwt(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

}
