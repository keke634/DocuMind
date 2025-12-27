package com.rag.ragweb.config;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {
    //处理redis的存取redisTemplate对象的数据转换
    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();
        redisTemplate.setConnectionFactory(factory);
        //配置String的序列化器，这个是专门处理String和字节数组的互转
        StringRedisSerializer stringRedisSerializer = new StringRedisSerializer();
        //这个用于java对象和json的互转
        ObjectMapper objectMapper = new ObjectMapper();
        //给objectMapper加上new JavaTimeModule()时间模块，这样它就能转时间为json了
        objectMapper.registerModule(new JavaTimeModule());
        //配置json的序列化器，是处理任意java对象和json的互转的，但是这个规则要自己制定，因为这个是专门处理复杂对象的，需要的java对象它也不知道，所以这个就是一个空壳，最终还是靠objectMapper来转
        Jackson2JsonRedisSerializer<Object> jackson2JsonRedisSerializer = new Jackson2JsonRedisSerializer<>(objectMapper, Object.class);
        //处理key的时候用string序列化器
        redisTemplate.setKeySerializer(stringRedisSerializer);
        redisTemplate.setHashKeySerializer(stringRedisSerializer);
        //处理value时用jackson2JsonRedisSerializer序列化器
        redisTemplate.setValueSerializer(jackson2JsonRedisSerializer);
        redisTemplate.setHashKeySerializer(jackson2JsonRedisSerializer);
        return redisTemplate;
    }

}
