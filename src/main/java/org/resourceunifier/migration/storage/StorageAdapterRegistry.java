package org.resourceunifier.migration.storage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class StorageAdapterRegistry {
    private final List<StorageMigrationAdapter> adapters = new ArrayList<>();

    public void register(StorageMigrationAdapter adapter) {
        adapters.add(adapter);
        adapters.sort(Comparator.comparingInt(StorageMigrationAdapter::priority));
    }

    public Optional<StorageMigrationAdapter> findAdapter(MigrationTarget target) {
        for (StorageMigrationAdapter adapter : adapters) {
            if (adapter.supports(target)) {
                return Optional.of(adapter);
            }
        }
        return Optional.empty();
    }

    public List<StorageMigrationAdapter> adapters() {
        return List.copyOf(adapters);
    }
}
