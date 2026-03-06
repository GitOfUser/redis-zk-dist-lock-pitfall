package com.example.distlock;

import com.example.distlock.service.InventoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
public class InventoryServiceTest {

    @Autowired
    private InventoryService inventoryService;

    @BeforeEach
    void setUp() {
        inventoryService.resetInventory(1000);
    }

    @Test
    void testRedisLockConcurrency() throws InterruptedException {
        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    inventoryService.decreaseInventoryWithRedisLock("TEST001");
                    successCount.incrementAndGet();
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertEquals(threadCount, successCount.get(), "所有线程应该都成功获取锁");
        assertEquals(1000 - threadCount, inventoryService.getInventory(), "库存应该正确扣减");
    }

    @Test
    void testRedisWatchdogLock() {
        inventoryService.resetInventory(100);
        
        int result1 = inventoryService.decreaseInventoryWithRedisWatchdog("TEST002");
        assertEquals(99, result1);
        
        int result2 = inventoryService.decreaseInventoryWithRedisWatchdog("TEST002");
        assertEquals(98, result2);
    }

    @Test
    void testZkLock() {
        inventoryService.resetInventory(100);
        
        int result1 = inventoryService.decreaseInventoryWithZkLock("TEST003");
        assertEquals(99, result1);
        
        int result2 = inventoryService.decreaseInventoryWithZkLock("TEST003");
        assertEquals(98, result2);
    }

    @Test
    void testRetryMechanism() {
        inventoryService.resetInventory(10);
        
        for (int i = 0; i < 5; i++) {
            inventoryService.decreaseInventoryWithRetry("TEST004");
        }
        
        assertEquals(5, inventoryService.getInventory());
    }
}
