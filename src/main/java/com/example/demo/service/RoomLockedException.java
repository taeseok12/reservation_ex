package com.example.demo.service;

public class RoomLockedException extends RuntimeException {
    private final Long roomId;
    public RoomLockedException(Long roomId, String message) {
        super(message);
        this.roomId = roomId;
    }
    public Long getRoomId() { return roomId; }
}
