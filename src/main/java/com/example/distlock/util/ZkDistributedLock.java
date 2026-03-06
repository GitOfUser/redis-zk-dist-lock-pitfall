package com.example.distlock.util;

import com.example.distlock.exception.LockException;
import org.apache.curator.framework.CuratorFramework;
import org.apache.curator.framework.recipes.locks.InterProcessMutex;
import org.apache.zookeeper.KeeperException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@Component
public class ZkDistributedLock {

    private static final Logger logger = LoggerFactory.getLogger(ZkDistributedLock.class);
    private static final String LOCKS_ROOT = "/locks";

    @Autowired
    private CuratorFramework curatorFramework;

    public boolean tryLock(String lockKey, long timeout, TimeUnit unit) {
        String lockPath = makeLockPath(lockKey);
        InterProcessMutex mutex = new InterProcessMutex(curatorFramework, lockPath);
        try {
            return mutex.acquire(timeout, unit);
        } catch (Exception e) {
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new LockException("获取 ZooKeeper 锁失败", e);
        }
    }

    public void unlock(String lockKey) {
        String lockPath = makeLockPath(lockKey);
        InterProcessMutex mutex = new InterProcessMutex(curatorFramework, lockPath);
        try {
            mutex.release();
        } catch (Exception e) {
            logger.error("释放 ZooKeeper 锁失败：lockKey={}", lockKey, e);
        }
    }

    public <T> T executeWithZkLock(
            String lockKey,
            long waitTime,
            TimeUnit unit,
            Supplier<T> supplier) {
        String lockPath = makeLockPath(lockKey);
        InterProcessMutex mutex = new InterProcessMutex(curatorFramework, lockPath);
        try {
            if (mutex.acquire(waitTime, unit)) {
                try {
                    return supplier.get();
                } finally {
                    mutex.release();
                }
            }
            throw new LockException("获取 ZooKeeper 锁超时");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LockException("获取 ZooKeeper 锁中断", e);
        } catch (Exception e) {
            throw new LockException("执行 ZooKeeper 锁失败", e);
        }
    }

    private String makeLockPath(String lockKey) {
        return org.apache.curator.utils.ZKPaths.makePath(LOCKS_ROOT, lockKey);
    }
}
