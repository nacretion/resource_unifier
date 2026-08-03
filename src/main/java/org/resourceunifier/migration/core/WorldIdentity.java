package org.resourceunifier.migration.core;

import net.minecraft.server.level.ServerLevel;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Objects;

/**
 * Stable identity for a save (overworld display name + seed fingerprint).
 * Kept as a top-level type so migration commands never depend on a missing nested/synthetic class.
 */
public record WorldIdentity(String levelName, String seedFingerprint, String id) {
    private static final String PREFIX = "ru:";

    public WorldIdentity {
        Objects.requireNonNull(levelName, "levelName");
        Objects.requireNonNull(seedFingerprint, "seedFingerprint");
        Objects.requireNonNull(id, "id");
    }

    public static WorldIdentity fromLevel(ServerLevel level) {
        String levelName = level.dimension().location().toString();
        long seed = level.getSeed();
        String seedFingerprint = fingerprintLong(seed);
        String id = PREFIX + safe(levelName) + ":" + seedFingerprint;
        return new WorldIdentity(levelName, seedFingerprint, id);
    }

    public static WorldIdentity from(ServerLevel level, String overworldLevelName) {
        String seedFingerprint = fingerprintLong(level.getSeed());
        String id = PREFIX + safe(overworldLevelName) + ":" + seedFingerprint;
        return new WorldIdentity(overworldLevelName, seedFingerprint, id);
    }

    private static String fingerprintLong(long seed) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(Long.toString(seed).getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash, 0, 8);
        } catch (NoSuchAlgorithmException e) {
            return Long.toHexString(seed);
        }
    }

    private static String safe(String value) {
        return value.replace(':', '_').replace('/', '_');
    }

    public boolean matches(WorldIdentity other) {
        return other != null && id.equals(other.id);
    }
}
