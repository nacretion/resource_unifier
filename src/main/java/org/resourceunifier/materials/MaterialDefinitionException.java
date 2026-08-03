package org.resourceunifier.materials;

/**
 * Critical failure in bundled material definitions.
 */
public final class MaterialDefinitionException extends RuntimeException {
    public MaterialDefinitionException(String message) {
        super(message);
    }

    public MaterialDefinitionException(String message, Throwable cause) {
        super(message, cause);
    }
}
