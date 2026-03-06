package com.example.distlock.controller;

import com.example.distlock.service.InventoryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private static final Logger logger = LoggerFactory.getLogger(InventoryController.class);

    @Autowired
    private InventoryService inventoryService;

    @PostMapping("/decrease/redis")
    public Map<String, Object> decreaseWithRedisLock(
            @RequestParam String productId,
            @RequestParam(defaultValue = "1") int count) {
        Map<String, Object> result = new HashMap<>();
        try {
            int finalInventory = -1;
            for (int i = 0; i < count; i++) {
                finalInventory = inventoryService.decreaseInventoryWithRedisLock(productId);
            }
            result.put("success", true);
            result.put("message", "扣减成功");
            result.put("finalInventory", finalInventory);
        } catch (Exception e) {
            logger.error("Redis 锁扣减库存失败", e);
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/decrease/redis-watchdog")
    public Map<String, Object> decreaseWithRedisWatchdog(
            @RequestParam String productId,
            @RequestParam(defaultValue = "1") int count) {
        Map<String, Object> result = new HashMap<>();
        try {
            int finalInventory = -1;
            for (int i = 0; i < count; i++) {
                finalInventory = inventoryService.decreaseInventoryWithRedisWatchdog(productId);
            }
            result.put("success", true);
            result.put("message", "扣减成功");
            result.put("finalInventory", finalInventory);
        } catch (Exception e) {
            logger.error("Redis Watchdog 锁扣减库存失败", e);
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/decrease/zk")
    public Map<String, Object> decreaseWithZkLock(
            @RequestParam String productId,
            @RequestParam(defaultValue = "1") int count) {
        Map<String, Object> result = new HashMap<>();
        try {
            int finalInventory = -1;
            for (int i = 0; i < count; i++) {
                finalInventory = inventoryService.decreaseInventoryWithZkLock(productId);
            }
            result.put("success", true);
            result.put("message", "扣减成功");
            result.put("finalInventory", finalInventory);
        } catch (Exception e) {
            logger.error("ZooKeeper 锁扣减库存失败", e);
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @PostMapping("/decrease/retry")
    public Map<String, Object> decreaseWithRetry(
            @RequestParam String productId,
            @RequestParam(defaultValue = "1") int count) {
        Map<String, Object> result = new HashMap<>();
        try {
            int finalInventory = -1;
            for (int i = 0; i < count; i++) {
                finalInventory = inventoryService.decreaseInventoryWithRetry(productId);
            }
            result.put("success", true);
            result.put("message", "扣减成功");
            result.put("finalInventory", finalInventory);
        } catch (Exception e) {
            logger.error("重试机制扣减库存失败", e);
            result.put("success", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    @GetMapping("/current")
    public Map<String, Object> getCurrentInventory() {
        Map<String, Object> result = new HashMap<>();
        result.put("inventory", inventoryService.getInventory());
        return result;
    }

    @PostMapping("/reset")
    public Map<String, Object> resetInventory(
            @RequestParam(defaultValue = "1000") int value) {
        Map<String, Object> result = new HashMap<>();
        inventoryService.resetInventory(value);
        result.put("success", true);
        result.put("message", "库存已重置");
        result.put("inventory", value);
        return result;
    }

    @PostMapping("/concurrent-test")
    public Map<String, Object> concurrentTest(
            @RequestParam String lockType,
            @RequestParam int threadCount,
            @RequestParam String productId) throws InterruptedException {
        Map<String, Object> result = new HashMap<>();
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    switch (lockType.toLowerCase()) {
                        case "redis":
                            inventoryService.decreaseInventoryWithRedisLock(productId);
                            break;
                        case "redis-watchdog":
                            inventoryService.decreaseInventoryWithRedisWatchdog(productId);
                            break;
                        case "zk":
                            inventoryService.decreaseInventoryWithZkLock(productId);
                            break;
                        default:
                            throw new IllegalArgumentException("未知的锁类型：" + lockType);
                    }
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    logger.error("并发测试失败", e);
                    failCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        long endTime = System.currentTimeMillis();
        executor.shutdown();

        result.put("success", true);
        result.put("threadCount", threadCount);
        result.put("lockType", lockType);
        result.put("successCount", successCount.get());
        result.put("failCount", failCount.get());
        result.put("totalTime", (endTime - startTime) + "ms");
        result.put("finalInventory", inventoryService.getInventory());

        return result;
    }
}
