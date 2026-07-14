package com.sky.config;

import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.PropertyAccessor;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.jsontype.impl.LaissezFaireSubTypeValidator;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;

/**
 * Redis 缓存配置
 * 确保读写时不会出现乱码
 */
@Configuration
public class RedisConfiguration {

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> redisTemplate = new RedisTemplate<>();//创建一个RedisTemplate对象
        redisTemplate.setConnectionFactory(connectionFactory);//连接工厂，告诉它要连接到哪个 Redis 服务器

        ObjectMapper mapper = new ObjectMapper();//创建一个ObjectMapper对象，负责java对象和json之间的转换
        mapper.setVisibility(PropertyAccessor.ALL, JsonAutoDetect.Visibility.ANY);//配置它对于其他对象属性的可见性，目前是全都可见
        mapper.activateDefaultTyping(LaissezFaireSubTypeValidator.instance, ObjectMapper.DefaultTyping.NON_FINAL);//启用类型信息，启用后才能在拿的时候正常获取对应类型对象，取的时候仍是该对象
        mapper.registerModule(new JavaTimeModule());//启用时间模块，启用后，能够正确处理时间对象

        StringRedisSerializer stringSerializer = new StringRedisSerializer();//创建序列化器，把字符串直接存为字符串
        org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer<Object> jsonSerializer =
                new org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer<>(mapper, Object.class);//创建序列化器，把对象转为json存为字符串

        //配置 Key 和 Value 的序列化方式
        redisTemplate.setKeySerializer(stringSerializer);//key用字符串序列化
        redisTemplate.setValueSerializer(jsonSerializer);//value用json序列化
        redisTemplate.setHashKeySerializer(stringSerializer);//hash的key用字符串序列化
        redisTemplate.setHashValueSerializer(jsonSerializer);//hash的value用json序列化

        redisTemplate.afterPropertiesSet();//初始化，触发 RedisTemplate 的初始化检查，确保所有必要的属性，否则报错
        return redisTemplate;
    }
}
