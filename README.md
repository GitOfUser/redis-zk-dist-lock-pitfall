# Redis 与 ZooKeeper 分布式锁实战项目

分布式锁实现，包含 Redis (Redisson) 和 ZooKeeper (Curator) 两种分布式锁方案。

## 技术栈

- **Spring Boot 3.2**
- **Redisson 3.24.3** - Redis 分布式锁客户端
- **ZooKeeper Curator 5.4.0** - ZooKeeper 分布式锁客户端
- **Resilience4j 2.2.0** - 重试机制
- **Java 17**

## 快速开始

### 1. 启动依赖服务

使用 Docker Compose 一键启动 Redis 和 ZooKeeper：

```bash
docker-compose up -d
```

### 2. 启动应用

```bash
mvn spring-boot:run
```

### 3. 访问 API

应用启动后访问：`http://localhost:8080`

## API 接口

### 库存扣减接口

#### 1. Redis 锁扣减库存
```bash
POST /api/inventory/decrease/redis?productId=PRODUCT001&count=1
```

#### 2. Redis Watchdog 锁扣减库存（自动续期）
```bash
POST /api/inventory/decrease/redis-watchdog?productId=PRODUCT001&count=1
```

#### 3. ZooKeeper 锁扣减库存
```bash
POST /api/inventory/decrease/zk?productId=PRODUCT001&count=1
```

#### 4. 重试机制扣减库存
```bash
POST /api/inventory/decrease/retry?productId=PRODUCT001&count=1
```

### 库存查询
```bash
GET /api/inventory/current
```

### 库存重置
```bash
POST /api/inventory/reset?value=1000
```

### 并发测试
```bash
POST /api/inventory/concurrent-test?lockType=redis&threadCount=100&productId=PRODUCT001
```

参数说明：
- `lockType`: 锁类型 (redis, redis-watchdog, zk)
- `threadCount`: 并发线程数
- `productId`: 产品 ID

## 核心功能

### 1. Redisson 分布式锁

**特点：**
- 支持 Watchdog 自动续期机制
- 避免锁过期时间 < 任务执行时间的问题
- 高并发场景性能好

**使用示例：**
```java
lockUtils.executeWithRedissonLock(
    "lockKey",
    3000,  // 等待时间 (ms)
    10000, // 租约时间 (ms)
    () -> {
        // 业务逻辑
        return result;
    }
);
```

### 2. ZooKeeper 分布式锁

**特点：**
- 强一致性保证
- 基于临时顺序节点实现
- 避免羊群效应

**使用示例：**
```java
zkDistributedLock.executeWithZkLock(
    "lockKey",
    3000,  // 等待时间
    TimeUnit.MILLISECONDS,
    () -> {
        // 业务逻辑
        return result;
    }
);
```

### 3. 重试机制

**特点：**
- 基于 Resilience4j 实现
- 可配置重试次数和间隔
- 智能异常过滤

**使用示例：**
```java
retryUtils.executeWithRetry(
    "operationName",
    3,              // 最大重试次数
    Duration.ofMillis(500),  // 重试间隔
    () -> {
        // 业务逻辑
        return result;
    }
);
```

## 避坑指南

### Redis 锁的过期时间坑

**问题：** 任务执行时间 > 锁过期时间 → 锁提前释放

**解决方案：** 使用 Redisson 的 Watchdog 机制自动续期
```java
lockUtils.executeWithRedissonLockWithWatchdog(
    "lockKey",
    3000,  // 等待时间
    () -> {
        // 业务逻辑 - 无需担心执行时间过长
        return result;
    }
);
```

### ZooKeeper 锁的羊群效应

**问题：** 大量节点同时竞争锁，锁释放时触发所有节点监听

**解决方案：** 使用 Curator 的 InterProcessMutex，内部已优化

## 压测对比

根据博客实测数据（JMeter 5.5，1000 并发）：

| 方案 | 并发量 | 平均耗时 (ms) | 错误率 |
|------|--------|--------------|--------|
| Redis 锁 | 1000 | 82 | 0.12% |
| ZooKeeper 锁 | 1000 | 217 | 0% |

**结论：**
- 高并发场景选择 Redis
- 强一致性要求选择 ZooKeeper

## 配置说明

### application.yml 关键配置

```yaml
# Redis 配置
spring:
  data:
    redis:
      timeout: 3000ms  # 连接超时 < 锁等待时间

# ZooKeeper 配置
curator:
  retry:
    base-sleep-time: 1000ms  # 重试基准时间
```

## 应用场景

- 电商秒杀
- 支付回调
- 库存扣减
- 分布式事务

## 项目结构

```
redis-zk-dist-lock-pitfall/
├── src/main/java/com/example/distlock/
│   ├── config/
│   │   ├── RedissonConfig.java      # Redisson 配置
│   │   └── CuratorConfig.java       # ZooKeeper 配置
│   ├── controller/
│   │   └── InventoryController.java # REST API
│   ├── exception/
│   │   ├── BusinessException.java   # 业务异常
│   │   └── LockException.java       # 锁异常
│   ├── service/
│   │   └── InventoryService.java    # 业务服务
│   ├── util/
│   │   ├── LockUtils.java           # Redis 锁工具
│   │   ├── ZkDistributedLock.java   # ZK 锁工具
│   │   └── RetryUtils.java          # 重试工具
│   └── DistLockApplication.java     # 启动类
├── src/test/java/
│   └── InventoryServiceTest.java    # 测试类
├── docker-compose.yml               # Docker 配置
├── application.yml                  # 应用配置
└── pom.xml                          # Maven 依赖
```

## 注意事项

1. **永远在 finally 中检查锁持有状态再释放**
2. **Redis 锁优先使用 Watchdog 机制**
3. **ZK 锁使用 Curator 封装好的互斥锁**
4. **生产环境请修改默认密码和配置**

## 参考博客

- [分布式锁双雄对决：Redis 与 ZooKeeper 生产级避坑指南](https://blog.csdn.net/qq_46020877/article/details/148981158)

## License

MIT
