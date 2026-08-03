package org.resourceunifier.migration.regionindex;

import com.mojang.logging.LogUtils;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Read-only enumeration of existing chunk coordinates from Anvil region headers.
 */
public final class AnvilRegionIndexReader {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Pattern REGION_FILE = Pattern.compile("^r\\.(-?\\d+)\\.(-?\\d+)\\.mca$");

    private AnvilRegionIndexReader() {
    }

    public static List<ChunkPos> listExistingChunks(Path regionDirectory) throws IOException {
        if (!Files.isDirectory(regionDirectory)) {
            return List.of();
        }

        List<ChunkPos> result = new ArrayList<>();
        try (Stream<Path> files = Files.list(regionDirectory)) {
            files.filter(path -> path.getFileName().toString().endsWith(".mca"))
                    .forEach(path -> readRegionFile(path, result));
        }
        return List.copyOf(result);
    }

    private static void readRegionFile(Path regionFile, List<ChunkPos> output) {
        Matcher matcher = REGION_FILE.matcher(regionFile.getFileName().toString());
        if (!matcher.matches()) {
            return;
        }

        int regionX = Integer.parseInt(matcher.group(1));
        int regionZ = Integer.parseInt(matcher.group(2));

        try (RandomAccessFile file = new RandomAccessFile(regionFile.toFile(), "r")) {
            if (file.length() < RegionHeaderParser.HEADER_BYTES) {
                LOGGER.warn("Skipping short region file {}", regionFile);
                return;
            }
            byte[] header = new byte[RegionHeaderParser.HEADER_BYTES];
            int read = file.read(header);
            if (read < RegionHeaderParser.HEADER_BYTES) {
                LOGGER.warn("Skipping corrupt region header {}", regionFile);
                return;
            }
            output.addAll(RegionHeaderParser.parseChunkPositions(header, regionX, regionZ));
        } catch (IOException ex) {
            LOGGER.warn("Failed reading region index {}: {}", regionFile, ex.getMessage());
        }
    }
}
