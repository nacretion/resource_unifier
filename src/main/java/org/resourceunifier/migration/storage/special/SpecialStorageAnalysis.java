package org.resourceunifier.migration.storage.special;

import java.util.List;

public record SpecialStorageAnalysis(
        String adapterId,
        boolean modPresent,
        boolean publicApiAvailable,
        int detectedTargets,
        int unsupportedTargets,
        List<String> notes
) {
}
