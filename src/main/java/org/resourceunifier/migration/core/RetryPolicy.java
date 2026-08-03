package org.resourceunifier.migration.core;

import org.resourceunifier.config.ResourceUnifierConfig;

public final class RetryPolicy {
    private final int maxAttempts;

    public RetryPolicy(int maxAttempts) {
        this.maxAttempts = Math.max(1, maxAttempts);
    }

    /**
     * {@code maxRetriesPerChunk} config is the number of retries after the first failure,
     * so total attempts = retries + 1.
     */
    public static RetryPolicy fromConfig() {
        int retries = 2;
        try {
            retries = ResourceUnifierConfig.MIGRATION_MAX_RETRIES_PER_CHUNK.get();
        } catch (Exception ignored) {
            // Config may be unavailable in pure unit tests.
        }
        return new RetryPolicy(retries + 1);
    }

    public static RetryPolicy perChunkDefault() {
        return new RetryPolicy(3);
    }

    public boolean shouldRetry(int attempt) {
        return attempt < maxAttempts;
    }

    public int maxAttempts() {
        return maxAttempts;
    }
}
