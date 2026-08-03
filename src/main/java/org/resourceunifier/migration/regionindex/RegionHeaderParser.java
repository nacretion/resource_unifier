package org.resourceunifier.migration.regionindex;

import net.minecraft.world.level.ChunkPos;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

public final class RegionHeaderParser {
    public static final int HEADER_BYTES = 8192;
    public static final int ENTRIES = 1024;

    private RegionHeaderParser() {
    }

    public static List<ChunkPos> parseChunkPositions(byte[] header, int regionX, int regionZ) {
        if (header.length < HEADER_BYTES) {
            throw new IllegalArgumentException("Region header must be at least " + HEADER_BYTES + " bytes");
        }

        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
        List<ChunkPos> chunks = new ArrayList<>();
        for (int index = 0; index < ENTRIES; index++) {
            int location = buffer.getInt(index * 4);
            if (location == 0) {
                continue;
            }
            int localX = index & 31;
            int localZ = (index >> 5) & 31;
            int chunkX = regionX * 32 + localX;
            int chunkZ = regionZ * 32 + localZ;
            chunks.add(new ChunkPos(chunkX, chunkZ));
        }
        return List.copyOf(chunks);
    }

    public static boolean entryExists(byte[] header, int localX, int localZ) {
        int index = (localX & 31) + (localZ & 31) * 32;
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
        int location = buffer.getInt(index * 4);
        return location != 0;
    }
}
