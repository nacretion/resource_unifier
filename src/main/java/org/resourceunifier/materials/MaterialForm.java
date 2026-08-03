package org.resourceunifier.materials;

import java.util.Locale;
import java.util.Optional;

/**
 * Supported shared resource forms for M1–M2.
 * Block forms also imply a BlockItem with the same registry id.
 */
public enum MaterialForm {
    ORE("ore", true, true),
    DEEPSLATE_ORE("deepslate_ore", true, true),
    RAW_MATERIAL("raw_material", false, true),
    INGOT("ingot", false, true),
    NUGGET("nugget", false, true),
    DUST("dust", false, true),
    STORAGE_BLOCK("storage_block", true, true),
    RAW_STORAGE_BLOCK("raw_storage_block", true, true);

    private final String key;
    private final boolean block;
    private final boolean item;

    MaterialForm(String key, boolean block, boolean item) {
        this.key = key;
        this.block = block;
        this.item = item;
    }

    public String key() {
        return key;
    }

    public boolean isBlock() {
        return block;
    }

    public boolean isItem() {
        return item;
    }

    /** Forms that are blocks (and therefore also have BlockItems). */
    public boolean isBlockForm() {
        return block;
    }

    /** Forms that exist only as standalone items (no block registry entry). */
    public boolean isItemOnly() {
        return item && !block;
    }

    public static Optional<MaterialForm> fromKey(String key) {
        if (key == null) {
            return Optional.empty();
        }
        String normalized = key.trim().toLowerCase(Locale.ROOT);
        for (MaterialForm form : values()) {
            if (form.key.equals(normalized)) {
                return Optional.of(form);
            }
        }
        return Optional.empty();
    }
}
