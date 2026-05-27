package com.example.ecommerce.application.port.out;

import java.util.concurrent.TimeUnit;

public interface InventoryLockPort {
    boolean tryLock(Long productId, long timeout, TimeUnit unit);
    void unlock(Long productId);
}
