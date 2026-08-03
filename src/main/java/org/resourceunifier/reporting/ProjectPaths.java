package org.resourceunifier.reporting;

import java.nio.file.Path;

public final class ProjectPaths {
    private ProjectPaths() {}

    public static Path reportsDir() {
        Path cwd = Path.of("").toAbsolutePath().normalize();
        if (cwd.getParent() != null && cwd.getParent().getFileName() != null
                && "run".equals(cwd.getParent().getFileName().toString())) {
            return cwd.getParent().getParent().resolve("reports");
        }
        return Path.of("reports").toAbsolutePath().normalize();
    }
}
