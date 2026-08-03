package org.resourceunifier.unification;

import net.minecraft.resources.ResourceLocation;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Deterministic fingerprint of a {@link ReplacementMap} for migration checkpoints and audits.
 */
public final class MappingHash {
    private MappingHash() {
    }

    public static String compute(ReplacementMap map) {
        List<String> lines = new ArrayList<>();
        appendMappings(lines, "item", map.itemIdMappings());
        appendMappings(lines, "block", map.blockIdMappings());
        map.mappingVersions().entrySet().stream()
                .sorted(Comparator.comparing(entry -> entry.getKey().value()))
                .forEach(entry -> lines.add(
                        "version:" + entry.getKey().value() + "=" + entry.getValue()
                ));
        lines.sort(String::compareTo);
        return sha256Hex(String.join("\n", lines));
    }

    public static boolean matches(String expected, String actual) {
        if (expected == null || actual == null) {
            return false;
        }
        return expected.equalsIgnoreCase(actual);
    }

    private static void appendMappings(
            List<String> lines,
            String kind,
            Map<ResourceLocation, ResourceLocation> mappings
    ) {
        mappings.entrySet().stream()
                .sorted(Comparator.comparing(Map.Entry::getKey))
                .forEach(entry -> lines.add(
                        kind + ":" + entry.getKey() + "->" + entry.getValue()
                ));
    }


    private static String sha256Hex(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                builder.append(String.format("%02x", value));
            }
            return builder.toString();
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
