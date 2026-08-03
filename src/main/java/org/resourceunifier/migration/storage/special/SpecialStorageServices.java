package org.resourceunifier.migration.storage.special;

import java.util.Objects;

public final class SpecialStorageServices {
    private static SpecialStorageService service;

    private SpecialStorageServices() {
    }

    public static synchronized void initialize(SpecialStorageService specialStorageService) {
        service = Objects.requireNonNull(specialStorageService, "specialStorageService");
    }

    public static synchronized SpecialStorageService service() {
        if (service == null) {
            throw new IllegalStateException("SpecialStorageServices not initialized");
        }
        return service;
    }
}
