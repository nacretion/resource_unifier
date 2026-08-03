package org.resourceunifier.migration.regionindex;

import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RegionHeaderParserTest {
    @Test
    void parsesExistingChunkEntries() {
        byte[] header = new byte[RegionHeaderParser.HEADER_BYTES];
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(0, 0x00000001);       // local (0,0)
        buffer.putInt(4 * 1, 0x00000100);   // local (1,0)

        List<ChunkPos> chunks = RegionHeaderParser.parseChunkPositions(header, 0, 0);
        assertEquals(2, chunks.size());
        assertTrue(chunks.contains(new ChunkPos(0, 0)));
        assertTrue(chunks.contains(new ChunkPos(1, 0)));
    }

    @Test
    void entryExistsChecksOffsetNonZero() {
        byte[] header = new byte[RegionHeaderParser.HEADER_BYTES];
        ByteBuffer buffer = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
        buffer.putInt(0, 0x00000002);
        assertTrue(RegionHeaderParser.entryExists(header, 0, 0));
        assertFalse(RegionHeaderParser.entryExists(header, 1, 0));
    }
}
