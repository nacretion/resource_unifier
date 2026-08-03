package org.resourceunifier.reporting;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Aggregated report for headless tin worldgen verification.
 */
public final class WorldgenScanReport {
    private final long seed;
    private final int chunksGenerated;
    private final long blocksScanned;
    private final long elapsedMs;
    private final Map<String, Long> counts;
    private final String verdict;

    public WorldgenScanReport(
            long seed,
            int chunksGenerated,
            long blocksScanned,
            long elapsedMs,
            Map<String, Long> counts,
            String verdict
    ) {
        this.seed = seed;
        this.chunksGenerated = chunksGenerated;
        this.blocksScanned = blocksScanned;
        this.elapsedMs = elapsedMs;
        this.counts = Map.copyOf(new LinkedHashMap<>(counts));
        this.verdict = verdict;
    }

    public long seed() {
        return seed;
    }

    public int chunksGenerated() {
        return chunksGenerated;
    }

    public long blocksScanned() {
        return blocksScanned;
    }

    public long elapsedMs() {
        return elapsedMs;
    }

    public Map<String, Long> counts() {
        return counts;
    }

    public String verdict() {
        return verdict;
    }

    public String toLogString() {
        String countLines = counts.entrySet().stream()
                .map(e -> "  " + e.getKey() + " = " + e.getValue())
                .collect(Collectors.joining("\n"));
        return """
                === Resource Unifier Worldgen Scan ===
                seed: %d
                chunks generated: %d
                blocks scanned: %d
                elapsed ms: %d
                counts:
                %s
                verdict: %s
                === End Worldgen Scan ===
                """.formatted(seed, chunksGenerated, blocksScanned, elapsedMs, countLines, verdict);
    }
}
