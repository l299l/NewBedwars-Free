package com.l299l.newbedwars.panel.auth;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class LoginLimiterTest {
    private final AtomicLong now = new AtomicLong(5_000_000);
    private final LoginLimiter limiter = new LoginLimiter(5, 600_000, now::get);

    @Test
    void locksAfterTheLimitForTheLockTime() {
        for (int i = 0; i < 4; i++) {
            limiter.failure("user:leon");
            assertEquals(0, limiter.lockedFor("user:leon"));
        }
        limiter.failure("user:leon");
        assertEquals(600_000, limiter.lockedFor("user:leon"));
        limiter.failure("user:leon");
        now.addAndGet(300_000);
        assertEquals(300_000, limiter.lockedFor("user:leon"));
        assertEquals(0, limiter.lockedFor("user:other"));
        now.addAndGet(300_000);
        assertEquals(0, limiter.lockedFor("user:leon"));
        limiter.failure("user:leon");
        assertEquals(0, limiter.lockedFor("user:leon"));
    }

    @Test
    void successAndOldFailuresAreForgotten() {
        for (int i = 0; i < 4; i++) limiter.failure("ip:1.2.3.4");
        limiter.success("ip:1.2.3.4");
        limiter.failure("ip:1.2.3.4");
        assertEquals(0, limiter.lockedFor("ip:1.2.3.4"));

        for (int i = 0; i < 3; i++) limiter.failure("user:x");
        now.addAndGet(600_001);
        for (int i = 0; i < 4; i++) limiter.failure("user:x");
        assertEquals(0, limiter.lockedFor("user:x"));
        limiter.failure("user:x");
        assertTrue(limiter.lockedFor("user:x") > 0);
        limiter.cleanup();
        assertTrue(limiter.lockedFor("user:x") > 0);
    }

    @Test
    void aLockIsNoticedOncePerLockWindow() {
        assertFalse(limiter.noticeLock("user:leon"));
        for (int i = 0; i < 5; i++) limiter.failure("user:leon");
        assertTrue(limiter.noticeLock("user:leon"));
        assertFalse(limiter.noticeLock("user:leon"));
        limiter.failure("user:leon");
        assertFalse(limiter.noticeLock("user:leon"));
        now.addAndGet(600_000);
        assertFalse(limiter.noticeLock("user:leon"));
        for (int i = 0; i < 5; i++) limiter.failure("user:leon");
        assertTrue(limiter.noticeLock("user:leon"));
    }

    @Test
    void beginAdmitsOnlyAsManyAttemptsAsAreLeft() {
        for (int i = 0; i < 5; i++) assertEquals(0, limiter.begin("ip:1"));
        assertTrue(limiter.begin("ip:1") > 0);
        limiter.end("ip:1");
        assertEquals(0, limiter.begin("ip:1"));
        assertEquals(0, limiter.begin("ip:other"));
    }

    @Test
    void failuresOfAdmittedAttemptsLockTheKey() {
        for (int i = 0; i < 5; i++) assertEquals(0, limiter.begin("ip:1"));
        for (int i = 0; i < 5; i++) limiter.failure("ip:1");
        assertEquals(600_000, limiter.lockedFor("ip:1"));
        assertEquals(600_000, limiter.begin("ip:1"));
        now.addAndGet(600_000);
        assertEquals(0, limiter.begin("ip:1"));
    }

    @Test
    void successFreesTheSlotsAndLeavesNoEntryBehind() {
        for (int i = 0; i < 4; i++) limiter.failure("user:a");
        assertEquals(0, limiter.begin("user:a"));
        limiter.success("user:a");
        for (int i = 0; i < 5; i++) assertEquals(0, limiter.begin("user:a"));
        for (int i = 0; i < 5; i++) limiter.end("user:a");
        assertEquals(0, limiter.lockedFor("user:a"));
        assertEquals(0, limiter.begin("user:b"));
        limiter.end("user:b");
        now.addAndGet(600_001);
        limiter.cleanup();
        for (int i = 0; i < 5; i++) assertEquals(0, limiter.begin("user:b"));
    }

    @Test
    void parallelRequestsCanNotPassBeforeTheLock() throws Exception {
        int threads = 40;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger admitted = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                if (limiter.begin("ip:9") == 0) admitted.incrementAndGet();
                return null;
            }));
        }
        start.countDown();
        for (Future<?> future : futures) future.get(10, TimeUnit.SECONDS);
        pool.shutdown();
        assertEquals(5, admitted.get());
    }
}
