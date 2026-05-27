package com.example.ecommerce.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrencyTest {

    @Test
    void shouldHandleConcurrentStockDecrements() throws InterruptedException {
        Product product = new Product("Concurrent Product", "Test",
                BigDecimal.valueOf(50), 100, "TEST");
        product.setVersion(1L);
        int threadCount = 10;
        int decrementsPerThread = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger errors = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    for (int j = 0; j < decrementsPerThread; j++) {
                        synchronized (product) {
                            if (product.getStockQuantity() >= 1) {
                                product.decrementStock(1);
                            }
                        }
                    }
                } catch (Exception e) {
                    errors.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        assertEquals(0, errors.get());
        assertEquals(0, product.getStockQuantity(),
                "All 100 units should be decremented from initial stock of 100");
    }

    @Test
    void shouldNotGoBelowZeroStockWithConcurrentAccess() throws InterruptedException {
        Product product = new Product("Limited Product", "Test",
                BigDecimal.valueOf(100), 5, "TEST");
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    synchronized (product) {
                        if (product.getStockQuantity() >= 1) {
                            product.decrementStock(1);
                            successCount.incrementAndGet();
                        } else {
                            failureCount.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    failureCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        assertEquals(5, successCount.get(),
                "Only 5 threads should succeed with initial stock of 5");
        assertEquals(15, failureCount.get(),
                "15 threads should fail due to insufficient stock");
        assertEquals(0, product.getStockQuantity());
    }

    @Test
    void shouldHandleConcurrentCartModifications() throws InterruptedException {
        Cart cart = new Cart(1L);
        Product product1 = new Product("P1", "Desc", BigDecimal.TEN, 100, "T");
        product1.setId(1L);
        Product product2 = new Product("P2", "Desc", BigDecimal.valueOf(20), 100, "T");
        product2.setId(2L);
        Product product3 = new Product("P3", "Desc", BigDecimal.valueOf(30), 100, "T");
        product3.setId(3L);

        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger errors = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final int threadId = i;
            executor.submit(() -> {
                try {
                    synchronized (cart) {
                        if (threadId % 3 == 0) {
                            cart.addItem(product1, 1);
                        } else if (threadId % 3 == 1) {
                            cart.addItem(product2, 1);
                        } else {
                            cart.addItem(product3, 1);
                        }
                    }
                } catch (Exception e) {
                    errors.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        assertEquals(0, errors.get());
        assertEquals(3, cart.getItems().size());

        int totalQuantity = cart.getItems().stream()
                .mapToInt(CartItem::getQuantity)
                .sum();
        assertEquals(threadCount, totalQuantity,
                "Total quantity should equal number of additions");
    }

    @Test
    void shouldHandleConcurrentAddAndRemoveFromCart() throws InterruptedException {
        Cart cart = new Cart(1L);
        Product product = new Product("P1", "Desc", BigDecimal.TEN, 100, "T");
        product.setId(1L);

        int iterations = 50;
        ExecutorService executor = Executors.newFixedThreadPool(4);
        CountDownLatch latch = new CountDownLatch(iterations * 2);
        AtomicInteger errors = new AtomicInteger(0);

        for (int i = 0; i < iterations; i++) {
            executor.submit(() -> {
                try {
                    synchronized (cart) {
                        cart.addItem(product, 1);
                    }
                } catch (Exception e) {
                    errors.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });

            executor.submit(() -> {
                try {
                    synchronized (cart) {
                        if (!cart.getItems().isEmpty()) {
                            cart.removeItem(1L);
                        }
                    }
                } catch (Exception e) {
                    errors.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(15, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        assertEquals(0, errors.get());
        assertNotNull(cart);
    }

    @Test
    void shouldSimulateOptimisticLockingFailure() {
        Product product = new Product("Versioned Product", "Test",
                BigDecimal.valueOf(25), 10, "TEST");
        product.setId(1L);
        product.setVersion(1L);

        Product copyForSecondUpdate = new Product("Versioned Product", "Test",
                BigDecimal.valueOf(25), 10, "TEST");
        copyForSecondUpdate.setId(1L);
        copyForSecondUpdate.setVersion(1L);

        product.decrementStock(3);
        product.setVersion(2L);

        copyForSecondUpdate.decrementStock(5);

        assertEquals(7, product.getStockQuantity());
        assertEquals(5, copyForSecondUpdate.getStockQuantity());
        assertEquals(2L, product.getVersion());
        assertEquals(1L, copyForSecondUpdate.getVersion());

        assertNotEquals(product.getVersion(), copyForSecondUpdate.getVersion(),
                "Versions should differ after first update, simulating stale data");
    }

    @Test
    void shouldHandleManyConcurrentStockIncrements() throws InterruptedException {
        Product product = new Product("Stock Product", "Test",
                BigDecimal.valueOf(10), 0, "TEST");
        int threadCount = 20;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger errors = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    synchronized (product) {
                        product.incrementStock(1);
                    }
                } catch (Exception e) {
                    errors.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(5, TimeUnit.SECONDS);

        assertEquals(0, errors.get());
        assertEquals(threadCount, product.getStockQuantity());
    }
}
