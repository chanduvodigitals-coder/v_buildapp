package com.homeworkout.clone.core.sync;

/**
 * Deterministic sync conflict resolution rules shared across local Room state and remote API pulls.
 */
public final class ConflictResolver {

    public enum Winner { LOCAL, REMOTE }

    private ConflictResolver() {}

    /** Last-write-wins using epoch millis; remote wins ties for server-authoritative consistency. */
    public static Winner resolveLastWriteWins(long localUpdatedAtMs, long remoteUpdatedAtMs) {
        return localUpdatedAtMs > remoteUpdatedAtMs ? Winner.LOCAL : Winner.REMOTE;
    }

    /** Append-only records (completed sessions, weight logs) are never overwritten by older pulls. */
    public static boolean shouldApplyAppendOnly(boolean alreadyExistsLocally) {
        return !alreadyExistsLocally;
    }
}
