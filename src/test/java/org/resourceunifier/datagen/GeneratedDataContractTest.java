package org.resourceunifier.datagen;

import org.junit.jupiter.api.Test;
import org.resourceunifier.recipes.TinRecipeIds;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Validates generated / handwritten data pack artifacts after {@code runData}.
 */
class GeneratedDataContractTest {
    private static final Path GENERATED = Path.of("src/generated/resources");
    private static final Path MAIN = Path.of("src/main/resources");
    private static final Pattern RESULT_ID = Pattern.compile("\"(?:id|result)\"\\s*:\\s*\"([^\"]+)\"");

    @Test
    void canonicalBlocksAreInExpectedTags() throws IOException {
        assertTagContains(GENERATED.resolve("data/c/tags/block/ores/tin.json"), "resource_unifier:tin_ore");
        assertTagContains(GENERATED.resolve("data/c/tags/block/ores/tin.json"), "resource_unifier:deepslate_tin_ore");
        assertTagContains(GENERATED.resolve("data/c/tags/block/storage_blocks/tin.json"), "resource_unifier:tin_block");
        assertTagContains(GENERATED.resolve("data/c/tags/block/storage_blocks/raw_tin.json"), "resource_unifier:raw_tin_block");
        assertTagContains(GENERATED.resolve("data/minecraft/tags/block/mineable/pickaxe.json"), "resource_unifier:tin_ore");
        assertTagContains(GENERATED.resolve("data/minecraft/tags/block/needs_stone_tool.json"), "resource_unifier:tin_ore");
        assertTagContains(GENERATED.resolve("data/minecraft/tags/block/needs_stone_tool.json"), "resource_unifier:deepslate_tin_ore");
        assertTagContains(GENERATED.resolve("data/minecraft/tags/block/needs_stone_tool.json"), "resource_unifier:tin_block");
        assertTagContains(GENERATED.resolve("data/minecraft/tags/block/needs_stone_tool.json"), "resource_unifier:raw_tin_block");

        Path iron = GENERATED.resolve("data/minecraft/tags/block/needs_iron_tool.json");
        if (Files.exists(iron)) {
            assertFalse(read(iron).contains("resource_unifier:tin_ore"));
        }
    }

    @Test
    void canonicalItemsAreInExpectedTags() throws IOException {
        assertTagContains(GENERATED.resolve("data/c/tags/item/raw_materials/tin.json"), "resource_unifier:raw_tin");
        assertTagContains(GENERATED.resolve("data/c/tags/item/ingots/tin.json"), "resource_unifier:tin_ingot");
        assertTagContains(GENERATED.resolve("data/c/tags/item/nuggets/tin.json"), "resource_unifier:tin_nugget");
        assertTagContains(GENERATED.resolve("data/c/tags/item/dusts/tin.json"), "resource_unifier:tin_dust");
        assertTagContains(GENERATED.resolve("data/c/tags/item/ores/tin.json"), "resource_unifier:tin_ore");
    }

    @Test
    void oreLootUsesRawTinSilkTouchAndFortune() throws IOException {
        assertOreLoot("tin_ore", "deepslate_tin_ore", "raw_tin");
    }

    @Test
    void extraOreLootUsesRawSilkTouchAndFortune() throws IOException {
        assertOreLoot("lead_ore", "deepslate_lead_ore", "raw_lead");
        assertOreLoot("uranium_ore", "deepslate_uranium_ore", "raw_uranium");
        assertOreLoot("nickel_ore", "deepslate_nickel_ore", "raw_nickel");
        assertOreLoot("silver_ore", "deepslate_silver_ore", "raw_silver");
    }

    @Test
    void storageLootDropsSelf() throws IOException {
        assertTrue(read(GENERATED.resolve("data/resource_unifier/loot_table/blocks/tin_block.json"))
                .contains("resource_unifier:tin_block"));
        assertTrue(read(GENERATED.resolve("data/resource_unifier/loot_table/blocks/raw_tin_block.json"))
                .contains("resource_unifier:raw_tin_block"));
        assertTrue(read(GENERATED.resolve("data/resource_unifier/loot_table/blocks/lead_block.json"))
                .contains("resource_unifier:lead_block"));
        assertTrue(read(GENERATED.resolve("data/resource_unifier/loot_table/blocks/raw_lead_block.json"))
                .contains("resource_unifier:raw_lead_block"));
    }

    private static void assertOreLoot(String ore, String deepslateOre, String raw) throws IOException {
        String loot = read(GENERATED.resolve("data/resource_unifier/loot_table/blocks/" + ore + ".json"));
        assertTrue(loot.contains("resource_unifier:" + raw), ore + " must drop " + raw);
        assertTrue(loot.contains("resource_unifier:" + ore), ore + " silk-touch must keep ore");
        assertTrue(loot.contains("silk_touch"));
        assertTrue(loot.contains("apply_bonus") || loot.contains("ore_drops") || loot.contains("fortune"));
        assertTrue(loot.contains("explosion_decay"));

        String deep = read(GENERATED.resolve("data/resource_unifier/loot_table/blocks/" + deepslateOre + ".json"));
        assertTrue(deep.contains("resource_unifier:" + raw));
        assertTrue(deep.contains("resource_unifier:" + deepslateOre));
    }

    @Test
    void recipesHaveCanonicalOutputsAndNoForeignIds() throws IOException {
        Path recipeDir = GENERATED.resolve("data/resource_unifier/recipe");
        assertTrue(Files.isDirectory(recipeDir), "runData must generate recipes under " + recipeDir);

        List<String> expected = List.of(
                TinRecipeIds.NUGGETS_TO_INGOT.getPath(),
                TinRecipeIds.INGOT_TO_NUGGETS.getPath(),
                TinRecipeIds.INGOTS_TO_BLOCK.getPath(),
                TinRecipeIds.BLOCK_TO_INGOTS.getPath(),
                TinRecipeIds.RAW_TO_BLOCK.getPath(),
                TinRecipeIds.BLOCK_TO_RAW.getPath(),
                TinRecipeIds.SMELTING_ORE.getPath(),
                TinRecipeIds.BLASTING_ORE.getPath(),
                TinRecipeIds.SMELTING_RAW.getPath(),
                TinRecipeIds.BLASTING_RAW.getPath(),
                TinRecipeIds.SMELTING_DUST.getPath(),
                TinRecipeIds.BLASTING_DUST.getPath()
        );
        for (String path : expected) {
            Path file = recipeDir.resolve(path + ".json");
            assertTrue(Files.exists(file), "missing recipe " + file);
            String json = read(file);
            assertTrue(json.contains("resource_unifier:"), "canonical namespace missing in " + file);
            assertFalse(json.contains("\"mekanism:"), "foreign mekanism id in " + file);
            assertFalse(json.contains("\"modern_industrialization:"), "foreign MI id in " + file);
            assertFalse(json.contains("enderio:powdered_tin"), "enderio powdered_tin must not appear as crafted id in " + file);

            Matcher matcher = RESULT_ID.matcher(json);
            boolean sawResult = false;
            while (matcher.find()) {
                String id = matcher.group(1);
                if (id.startsWith("minecraft:")) {
                    continue;
                }
                if (id.contains(":")) {
                    sawResult = true;
                    assertTrue(id.startsWith("resource_unifier:"), "non-canonical id in " + file + ": " + id);
                }
            }
            assertTrue(sawResult || json.contains("resource_unifier:tin_"), "expected canonical product in " + file);
        }
    }

    @Test
    void cookingProfileMatchesDocumentedMekanismValues() throws IOException {
        String smeltOre = read(GENERATED.resolve(
                "data/resource_unifier/recipe/" + TinRecipeIds.SMELTING_ORE.getPath() + ".json"));
        assertTrue(smeltOre.contains("\"cookingtime\": 200") || smeltOre.contains("\"cookingtime\":200"));
        assertTrue(smeltOre.contains("0.6"));

        String blastOre = read(GENERATED.resolve(
                "data/resource_unifier/recipe/" + TinRecipeIds.BLASTING_ORE.getPath() + ".json"));
        assertTrue(blastOre.contains("\"cookingtime\": 100") || blastOre.contains("\"cookingtime\":100"));

        String smeltDust = read(GENERATED.resolve(
                "data/resource_unifier/recipe/" + TinRecipeIds.SMELTING_DUST.getPath() + ".json"));
        assertTrue(smeltDust.contains("0.3"));
    }

    @Test
    void foreignTinRemovalBiomeModifiersExistWithModConditions() throws IOException {
        String mek = read(MAIN.resolve("data/resource_unifier/neoforge/biome_modifier/remove_mekanism_tin.json"));
        assertTrue(mek.contains("neoforge:remove_features"));
        assertTrue(mek.contains("mekanism:ore_tin_small"));
        assertTrue(mek.contains("mekanism:ore_tin_large"));
        assertTrue(mek.contains("neoforge:mod_loaded"));
        assertTrue(mek.contains("mekanism"));

        String mi = read(MAIN.resolve("data/resource_unifier/neoforge/biome_modifier/remove_modern_industrialization_tin.json"));
        assertTrue(mi.contains("modern_industrialization:ore_generator_tin"));
        assertTrue(mi.contains("modern_industrialization:deepslate_ore_generator_tin"));
    }

    @Test
    void canonicalWorldgenEntriesAreGenerated() throws IOException {
        assertTrue(Files.exists(GENERATED.resolve("data/resource_unifier/worldgen/configured_feature/tin_ore.json")));
        assertTrue(Files.exists(GENERATED.resolve("data/resource_unifier/worldgen/placed_feature/tin_ore.json")));
        assertTrue(Files.exists(GENERATED.resolve("data/resource_unifier/neoforge/biome_modifier/add_tin_ore.json")));

        String configured = read(GENERATED.resolve("data/resource_unifier/worldgen/configured_feature/tin_ore.json"));
        assertTrue(configured.contains("resource_unifier:tin_ore"));
        assertTrue(configured.contains("resource_unifier:deepslate_tin_ore"));
        assertTrue(configured.contains("minecraft:stone_ore_replaceables"));
        assertTrue(configured.contains("minecraft:deepslate_ore_replaceables"));
        assertTrue(configured.contains("\"size\": 9") || configured.contains("\"size\":9"));
    }

    @Test
    void noForeignOutputsAnywhereInOwnRecipeFolder() throws IOException {
        Path recipeDir = GENERATED.resolve("data/resource_unifier/recipe");
        try (Stream<Path> files = Files.walk(recipeDir)) {
            files.filter(p -> p.toString().endsWith(".json")).forEach(file -> {
                try {
                    String json = read(file);
                    assertFalse(json.contains("\"id\": \"mekanism:"), "mekanism result in " + file);
                    assertFalse(json.contains("\"id\": \"modern_industrialization:"), "MI result in " + file);
                    assertFalse(json.contains("\"id\": \"enderio:"), "enderio result in " + file);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            });
        }
    }

    private static void assertTagContains(Path tagFile, String id) throws IOException {
        assertTrue(Files.exists(tagFile), "missing tag file " + tagFile);
        assertTrue(read(tagFile).contains(id), tagFile + " should contain " + id);
    }

    private static String read(Path path) throws IOException {
        return Files.readString(path);
    }
}
