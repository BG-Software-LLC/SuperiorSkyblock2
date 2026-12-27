package com.bgsoftware.superiorskyblock.chunkengine;

import java.util.Objects;
import java.util.UUID;

/** Physical chunk address within a sector's loaded world, not a portable asset ID. */
public final class ChunkAddress {
    private final UUID worldId;
    private final int x;
    private final int z;

    public ChunkAddress(UUID worldId, int x, int z) {
        this.worldId = Objects.requireNonNull(worldId);
        this.x = x;
        this.z = z;
    }

    public UUID getWorldId() { return worldId; }
    public int getX() { return x; }
    public int getZ() { return z; }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof ChunkAddress)) return false;
        ChunkAddress address = (ChunkAddress) other;
        return x == address.x && z == address.z && worldId.equals(address.worldId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(worldId, x, z);
    }
}
