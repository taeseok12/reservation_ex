package com.example.demo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class LockOrchestrator {
    private final ThreadPoolTaskExecutor executor;
    private final LockHolderService lockHolderService;

    // 현재 진행중 세션 (roomId → session)
    private final ConcurrentMap<Long, LockSession> activeSessions = new ConcurrentHashMap<>();

    public Map<Long, LockSession> getActiveSessions() { return activeSessions; }

    public EnterResult enter(Long roomId, Integer holdSeconds) {
        // 동일 방에 대한 중복 세션 즉시 차단
        if (activeSessions.containsKey(roomId)) {
            throw new RoomLockedException(roomId, "다른 사용자가 이미 예약 진입 중입니다.");
        }

        LockSession session = new LockSession(roomId, holdSeconds);
        activeSessions.put(roomId, session);

        // 백그라운드에서 실제 DB 락 획득 시도
        CompletableFuture.runAsync(() -> {
            try {
                lockHolderService.holdWithinTransaction(session);
            } catch (Exception e) {
                log.warn("[lock-holder] Failed to hold lock for room {}: {}", roomId, e.toString());
                session.lockAcquired = false;
                session.getReady().countDown();
            } finally {
                activeSessions.remove(roomId);
            }
        }, executor);

        // 락 획득 결과를 기다림(여유 5초)
        try {
            boolean signaled = session.getReady().await(5, TimeUnit.SECONDS);
            if (!signaled || !session.lockAcquired) {
                activeSessions.remove(roomId);
                throw new RoomLockedException(roomId, "DB 락 획득에 실패했습니다. 다른 사용자가 점유 중일 수 있습니다.");
            }
        } catch (InterruptedException e) {
            activeSessions.remove(roomId);
            Thread.currentThread().interrupt();
            throw new RoomLockedException(roomId, "락 대기 중 인터럽트가 발생했습니다.");
        }

        Instant expireAt = session.getCreatedAt().plusSeconds(session.getHoldSeconds());
        return new EnterResult(session.getToken(), expireAt.toEpochMilli(), session.getHoldSeconds());
    }

    public void confirm(String token) {
        LockSession s = findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("세션이 존재하지 않습니다."));
        s.decideConfirm();
    }

    public void cancel(String token) {
        LockSession s = findByToken(token)
                .orElseThrow(() -> new IllegalArgumentException("세션이 존재하지 않습니다."));
        s.decideCancel();
    }

    /** 토큰으로 활성 세션 찾기 */
    private Optional<LockSession> findByToken(String token) {
        return activeSessions.values().stream()
                .filter(s -> s.getToken().equals(token))
                .findFirst();
    }

    /** 컨트롤러 응답 DTO */
    public static record EnterResult(String token, long expireAtMillis, int holdSeconds) {}
}
