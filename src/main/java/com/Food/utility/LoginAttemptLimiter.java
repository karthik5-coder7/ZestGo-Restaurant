package com.Food.utility;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Simple in-memory limiter for repeated failed logins.
 *
 * After MAX_ATTEMPTS failed logins for the same email and IP address,
 * the key is locked for LOCK_MILLIS. The lock expires by itself.
 */
public final class LoginAttemptLimiter {

    private static final int MAX_ATTEMPTS = 5;

    private static final long LOCK_MILLIS =
            15L * 60L * 1000L;

    private static final Map<String, Entry> ATTEMPTS =
            new HashMap<>();

    private LoginAttemptLimiter() {
        // Utility class
    }

    private static final class Entry {
        int count;
        long lockedUntil;
        long lastFailure;
    }

    public static synchronized boolean isLocked(String key) {

        Entry entry = ATTEMPTS.get(key);

        if (entry == null) {
            return false;
        }

        long now = System.currentTimeMillis();

        if (entry.lockedUntil > now) {
            return true;
        }

        if (now - entry.lastFailure > LOCK_MILLIS) {
            ATTEMPTS.remove(key);
        }

        return false;
    }

    /**
     * Records a failed login. Returns true when the key is now locked.
     */
    public static synchronized boolean recordFailure(String key) {

        long now = System.currentTimeMillis();

        Entry entry = ATTEMPTS.get(key);

        if (entry == null) {
            entry = new Entry();
            ATTEMPTS.put(key, entry);
        }

        entry.count++;
        entry.lastFailure = now;

        if (entry.count >= MAX_ATTEMPTS) {
            entry.lockedUntil = now + LOCK_MILLIS;
            entry.count = 0;
            cleanupIfLarge(now);
            return true;
        }

        return false;
    }

    public static synchronized void recordSuccess(String key) {
        ATTEMPTS.remove(key);
    }

    private static void cleanupIfLarge(long now) {

        if (ATTEMPTS.size() < 5000) {
            return;
        }

        Iterator<Map.Entry<String, Entry>> it =
                ATTEMPTS.entrySet().iterator();

        while (it.hasNext()) {

            Entry entry = it.next().getValue();

            if (entry.lockedUntil <= now &&
                    now - entry.lastFailure > LOCK_MILLIS) {
                it.remove();
            }
        }
    }
}
