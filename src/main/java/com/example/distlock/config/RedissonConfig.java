package com.example.distlock.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RedissonConfig {

    @Value("${redisson.address:redis://localhost:6379}")
    private String redisAddress;

    @Value("${redisson.connection-timeout:10000}")
    private int connectionTimeout;

    @Value("${redisson.timeout:3000}")
    private int timeout;

    @Bean
    public RedissonClient redissonClient() {
        Config config = new Config();
        config.useSingleServer()
                .setAddress(redisAddress)
                .setConnectionTimeout(connectionTimeout)
                .setTimeout(timeout);
        return Redisson.create(config);
    }
}
