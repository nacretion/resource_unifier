package org.resourceunifier.migration.reporting;

public enum MigrationVerifyVerdict {
    VERIFIED_SUPPORTED_SCOPE,
    VERIFIED_WITH_UNSUPPORTED_STORAGES,
    FAILED_FOREIGN_RESOURCES_REMAIN,
    INCOMPLETE_QUEUE
}
