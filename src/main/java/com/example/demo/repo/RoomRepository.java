package com.example.demo.repo;

import com.example.demo.domain.Room;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface RoomRepository extends JpaRepository<Room, Long> {

    // 기본 경로: JPQL + PESSIMISTIC_WRITE (가장 호환성 좋음)
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Room r where r.id = :id")
    Optional<Room> findForUpdate(@Param("id") Long id);

    // (옵션) 네이티브 FOR UPDATE — 필요 시 LockHolderService에서 이 메서드 사용
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(value = "select * from rooms where id = :id for update", nativeQuery = true)
    Optional<Room> findForUpdateNative(@Param("id") Long id);
}
