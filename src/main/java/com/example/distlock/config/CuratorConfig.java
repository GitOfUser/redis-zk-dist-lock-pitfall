package com.example.distlock.config;

import org.apache.curator.RetryPolicy;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.CuratorFrameworkFactory;
import org.apache.curator.retry.ExponentialBackoff;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class CuratorConfig {

    @Value("${curator.zookeeper.connect-string:localhost:2181}")
    private String connectString;

    @Value("${curator.zookeeper.session-timeout-ms:30000}")
    private int sessionTimeoutMs;

    @Value("${curator.zookeeper.connection-timeout-ms:15000}")
    private int connectionTimeoutMs;

    @Value("${curator.zookeeper.namespace:dist-lock}")
    private String namespace;

    @Value("${curator.retry.base-sleep-time:1000}")
    private int baseSleepTimeMs;

    @Value("${curator.retry.max-retries:3}")
    private int maxRetries;

    @Bean
    public CuratorFramework curatorFramework() {
        RetryPolicy retryPolicy = new ExponentialBackoff(baseSleepTimeMs, maxRetries);
        
        CuratorFramework client = CuratorFrameworkFactory.builder()
                .connectString(connectString)
                .sessionTimeoutMs(sessionTimeoutMs)
                .connectionTimeoutMs(connectionTimeoutMs)
                .namespace(namespace)
                .retryPolicy(retryPolicy)
                .build();
        
        client.start();
        return client;
    }
}
