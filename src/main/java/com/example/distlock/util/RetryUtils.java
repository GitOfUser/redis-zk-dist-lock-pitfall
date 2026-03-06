package com.example.distlock.util;

import com.example.distlock.exception.BusinessException;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Supplier;

@Component
public class RetryUtils {

    public <T> T executeWithRetry(
            String operationName,
            int maxAttempts,
            Duration waitDuration,
            Supplier<T> supplier) {
        RetryConfig config = RetryConfig.custom()
                .maxAttempts(maxAttempts)
                .waitDuration(waitDuration)
                .retryOnException(e -> !(e instanceof BusinessException))
                .build();

        Retry retry = Retry.of(operationName, config);
        return Retry.decorateSupplier(retry, supplier).get();
    }
}
