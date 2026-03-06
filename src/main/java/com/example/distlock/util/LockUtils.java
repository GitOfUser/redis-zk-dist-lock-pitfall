package com.example.distlock.util;

import com.example.distlock.exception.BusinessException;
import com.example.distlock.exception.LockException;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
public class LockUtils {

    @Autowired
    private RedissonClient redissonClient;

    public <T> T executeWithRedissonLock(
            String lockKey,
            long waitTime,
            long leaseTime,
            Supplier<T> supplier) {
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(waitTime, leaseTime, TimeUnit.MILLISECONDS)) {
                try {
                    return supplier.get();
                } finally {
                    if (lock.isHeldByCurrentThread()) {
                        lock.unlock();
                    }
                }
            }
            throw new BusinessException("系统繁忙，请重试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockException("获取锁中断", e);
        }
    }

    public <T> T executeWithRedissonLockWithWatchdog(
            String lockKey,
            long waitTime,
            Supplier<T> supplier) {
        RLock lock = redissonClient.getLock(lockKey);
        try {
            if (lock.tryLock(waitTime, TimeUnit.MILLISECONDS)) {
                try {
                    return supplier.get();
                } finally {
                    if (lock.isHeldByCurrentThread()) {
                        lock.unlock();
                    }
                }
            }
            throw new BusinessException("系统繁忙，请重试");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockException("获取锁中断", e);
        }
    }
}
