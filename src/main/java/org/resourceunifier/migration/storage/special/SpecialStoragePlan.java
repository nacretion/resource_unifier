package org.resourceunifier.migration.storage.special;

import java.util.List;

public record SpecialStoragePlan(
        String adapterId,
        int wouldReplace,
        int unsupported,
        boolean applyBlocked,
        List<String> notes
) {
}
