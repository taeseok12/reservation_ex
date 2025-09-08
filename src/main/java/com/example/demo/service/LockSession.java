package com.example.demo.service;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

public class LockSession {
    private final Long roomId;
    private final String token;
    private final int holdSeconds;
    private final Instant createdAt = Instant.now();

    public final CountDownLatch ready = new CountDownLatch(1);
    volatile boolean lockAcquired = false;
    private final AtomicReference<LockDecision> decision = new AtomicReference<>(LockDecision.PENDING);

    public LockSession(Long roomId, Integer holdSeconds) {
        this.roomId = roomId;
        this.holdSeconds = (holdSeconds == null ? 30 : holdSeconds);
        this.token = UUID.randomUUID().toString();
    }

    public Long getRoomId() { return roomId; }
    public String getToken() { return token; }
    public int getHoldSeconds() { return holdSeconds; }
    public Instant getCreatedAt() { return createdAt; }
    public CountDownLatch getReady() { return ready; }
    public AtomicReference<LockDecision> getDecision() { return decision; }

    public void decideConfirm() { decision.compareAndSet(LockDecision.PENDING, LockDecision.CONFIRM); }
    public void decideCancel() { decision.compareAndSet(LockDecision.PENDING, LockDecision.CANCEL); }
}
