package org.resourceunifier.migration.storage.special;

import java.util.List;

public record SpecialStorageResult(
        String adapterId,
        String phase,
        int replaced,
        int unsupported,
        boolean success,
        boolean applyBlocked,
        List<String> notes
) {
}
