package com.example.distlock.service;

import com.example.distlock.util.LockUtils;
import com.example.distlock.util.RetryUtils;
import com.example.distlock.util.ZkDistributedLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class InventoryService {

    private static final Logger logger = LoggerFactory.getLogger(InventoryService.class);
    
    private final AtomicInteger inventory = new AtomicInteger(1000);

    @Autowired
    private LockUtils lockUtils;

    @Autowired
    private ZkDistributedLock zkDistributedLock;

    @Autowired
    private RetryUtils retryUtils;

    public int decreaseInventoryWithRedisLock(String productId) {
        return lockUtils.executeWithRedissonLock(
                "inventory:" + productId,
                3000, 
                10000, 
                () -> {
                    logger.info("Redis 锁 - 产品 {} 当前库存：{}", productId, inventory.get());
                    try {
                        Thread.sleep(100); 
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    int current = inventory.decrementAndGet();
                    logger.info("Redis 锁 - 产品 {} 扣减后库存：{}", productId, current);
                    return current;
                }
        );
    }

    public int decreaseInventoryWithRedisWatchdog(String productId) {
        return lockUtils.executeWithRedissonLockWithWatchdog(
                "inventory:" + productId,
                3000,
                () -> {
                    logger.info("Redis Watchdog 锁 - 产品 {} 当前库存：{}", productId, inventory.get());
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    int current = inventory.decrementAndGet();
                    logger.info("Redis Watchdog 锁 - 产品 {} 扣减后库存：{}", productId, current);
                    return current;
                }
        );
    }

    public int decreaseInventoryWithZkLock(String productId) {
        return zkDistributedLock.executeWithZkLock(
                "inventory:" + productId,
                3000,
                TimeUnit.MILLISECONDS,
                () -> {
                    logger.info("ZooKeeper 锁 - 产品 {} 当前库存：{}", productId, inventory.get());
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    int current = inventory.decrementAndGet();
                    logger.info("ZooKeeper 锁 - 产品 {} 扣减后库存：{}", productId, current);
                    return current;
                }
        );
    }

    public int decreaseInventoryWithRetry(String productId) {
        return retryUtils.executeWithRetry(
                "decrease-inventory-" + productId,
                3,
                Duration.ofMillis(500),
                () -> {
                    logger.info("重试机制 - 产品 {} 当前库存：{}", productId, inventory.get());
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                    int current = inventory.decrementAndGet();
                    if (current < 0) {
                        throw new RuntimeException("库存不足");
                    }
                    logger.info("重试机制 - 产品 {} 扣减后库存：{}", productId, current);
                    return current;
                }
        );
    }

    public int getInventory() {
        return inventory.get();
    }

    public void resetInventory(int value) {
        inventory.set(value);
        logger.info("库存已重置为：{}", value);
    }
}
