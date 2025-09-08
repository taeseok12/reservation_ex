package com.example.demo.service;

import com.example.demo.domain.Room;
import com.example.demo.domain.RoomStatus;
import com.example.demo.repo.RoomRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.interceptor.TransactionAspectSupport;

import java.time.Instant;

@Slf4j
@Service
@RequiredArgsConstructor
public class LockHolderService {
    private final RoomRepository roomRepository;

    /**
     * 트랜잭션을 열고 DB 비관적 락을 획득한 뒤 holdSeconds 동안 유지.
     * confirm → commit(RESERVED), cancel/timeout → rollback.
     * (데모 전용)
     */
    @Transactional
    public void holdWithinTransaction(LockSession session) {
        String th = Thread.currentThread().getName();
        Long roomId = session.getRoomId();
        log.info("[{}] Trying PESSIMISTIC_WRITE on room {}", th, roomId);

        // JPQL 경로(가장 안정)
        Room room = roomRepository.findForUpdate(roomId)
                .orElseThrow(() -> new IllegalArgumentException("Room not found: " + roomId));

        session.lockAcquired = true;
        session.getReady().countDown();
        log.info("[{}] Lock ACQUIRED on room {}. Holding up to {}s.", th, roomId, session.getHoldSeconds());

        Instant deadline = session.getCreatedAt().plusSeconds(session.getHoldSeconds());
        while (Instant.now().isBefore(deadline) && session.getDecision().get() == LockDecision.PENDING) {
            try { Thread.sleep(200); } catch (InterruptedException ignored) {}
        }

        if (session.getDecision().get() == LockDecision.CONFIRM) {
            room.setStatus(RoomStatus.RESERVED);
            roomRepository.save(room); // commit
            log.info("[{}] CONFIRM → commit, room {} reserved", th, roomId);
            return;
        }

        // cancel 또는 timeout → rollback
        TransactionAspectSupport.currentTransactionStatus().setRollbackOnly();
        log.info("[{}] {} → rollback, room {} unchanged",
                th, session.getDecision().get() == LockDecision.CANCEL ? "CANCEL" : "TIMEOUT", roomId);
    }
}
