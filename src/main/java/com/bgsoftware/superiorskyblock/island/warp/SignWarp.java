package com.bgsoftware.superiorskyblock.island.warp;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.warps.IslandWarp;
import com.bgsoftware.superiorskyblock.api.world.Dimension;
import com.bgsoftware.superiorskyblock.api.world.WorldInfo;
import com.bgsoftware.superiorskyblock.api.wrappers.WorldPosition;
import com.bgsoftware.superiorskyblock.core.ChunkPosition;
import com.bgsoftware.superiorskyblock.core.IslandWorlds;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.world.chunk.ChunkLoadReason;
import com.bgsoftware.superiorskyblock.world.chunk.ChunksProvider;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import java.util.List;

public class SignWarp {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private SignWarp() {

    }

    @Nullable
    public static IslandWarp getWarpFromSign(Island island, Sign sign, Location signLocation) {
        List<IslandWarp> warps = island.getWarps(signLocation);

        if (warps.size() <= 1)
            return warps.isEmpty() ? null : warps.get(0);

        // There are multiple warps in the block of the sign, we only want the one that belongs to the sign.
        IslandWarp signWarp = null;

        for (IslandWarp islandWarp : warps) {
            if (isCreatedFromSign(islandWarp, sign))
                signWarp = islandWarp;
        }

        return signWarp;
    }

    public static void trySignWarpBreak(IslandWarp islandWarp, CommandSender commandSender) {
        String warpWorldName = islandWarp.getWorldName();
        World warpWorld = Bukkit.getWorld(warpWorldName);
        if (warpWorld == null) {
            WorldInfo warpWorldInfo = plugin.getGrid().getIslandsWorldInfo(islandWarp.getIsland(), warpWorldName);
            if (warpWorldInfo == null)
                return;
            Dimension warpDimension = warpWorldInfo.getDimension();
            WorldPosition warpPosition = islandWarp.getPosition();
            IslandWorlds.accessIslandWorldAsync(islandWarp.getIsland(), warpDimension, true, islandWorldResult -> {
                islandWorldResult.ifRight(Throwable::printStackTrace).ifLeft(world -> {
                    Location warpLocation = warpPosition.toLocation(world);
                    trySignWarpBreakWorldLoaded(islandWarp, warpLocation, commandSender);
                });
            });
        } else {
            Location warpLocation = islandWarp.getLocation();
            trySignWarpBreakWorldLoaded(islandWarp, warpLocation, commandSender);
        }
    }

    private static void trySignWarpBreakWorldLoaded(IslandWarp islandWarp, Location warpLocation, CommandSender commandSender) {
        ChunksProvider.loadChunk(ChunkPosition.of(warpLocation), ChunkLoadReason.WARP_SIGN_BREAK, chunk -> {
            trySignWarpBreakChunkLoaded(islandWarp, warpLocation, commandSender);
        });
    }

    private static void trySignWarpBreakChunkLoaded(IslandWarp islandWarp, Location warpLocation, CommandSender commandSender) {
        Block signBlock = warpLocation.getBlock();
        BlockState blockState = signBlock.getState();

        // We check for a sign block at the warp's location.
        if (!(blockState instanceof Sign))
            return;

        Sign sign = (Sign) blockState;

        if (!hasWarpLines(islandWarp, sign))
            return;

        // The sign may belong to another warp in the same block.
        for (IslandWarp otherWarp : islandWarp.getIsland().getWarps(warpLocation)) {
            if (!otherWarp.equals(islandWarp) && isCreatedFromSign(otherWarp, sign))
                return;
        }

        // Detected warp sign
        signBlock.setType(Material.AIR);
        signBlock.getWorld().dropItemNaturally(warpLocation, new ItemStack(blockState.getType()));

        Message.DELETE_WARP_SIGN_BROKE.send(commandSender);
    }

    private static boolean isCreatedFromSign(IslandWarp islandWarp, Sign sign) {
        // The lines of the sign do not have to contain the name of the warp, so they are not enough to tell warps apart.
        // Warps of signs are always created in the middle of the block with no pitch, see IslandSigns#handleSignPlace
        WorldPosition warpPosition = islandWarp.getPosition();
        return warpPosition.getX() == sign.getX() + 0.5 && warpPosition.getY() == sign.getY() &&
                warpPosition.getZ() == sign.getZ() + 0.5 && warpPosition.getPitch() == 0 &&
                hasWarpLines(islandWarp, sign);
    }

    private static boolean hasWarpLines(IslandWarp islandWarp, Sign sign) {
        List<String> configSignWarp = plugin.getSettings().getSignWarp();
        String[] signLines = sign.getLines();

        for (int i = 0; i < signLines.length && i < configSignWarp.size(); ++i) {
            if (!signLines[i].equals(configSignWarp.get(i).replace("{0}", islandWarp.getName())))
                return false;
        }

        return true;
    }

}
