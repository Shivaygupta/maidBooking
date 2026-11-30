package com.example.maid_booking.service;

import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

@Component
public class PerMaidLockManager {
    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();

    public ReentrantLock getLock(String maidId) {
        return locks.computeIfAbsent(maidId, id -> new ReentrantLock(true));
    }
}
