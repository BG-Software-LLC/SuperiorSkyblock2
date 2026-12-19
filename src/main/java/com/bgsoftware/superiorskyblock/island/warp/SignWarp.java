package com.bgsoftware.superiorskyblock.island.warp;

import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.warps.IslandWarp;
import com.bgsoftware.superiorskyblock.core.ChunkPosition;
import com.bgsoftware.superiorskyblock.core.IslandWorlds;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.world.chunk.ChunkLoadReason;
import com.bgsoftware.superiorskyblock.world.chunk.ChunksProvider;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Sign;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class SignWarp {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private SignWarp() {

    }

    public static void trySignWarpBreak(IslandWarp islandWarp, CommandSender commandSender) {
        Location warpLocation = islandWarp.getLocation();
        if (warpLocation.getWorld() == null) {
            IslandWorlds.accessIslandWorldAsync(islandWarp.getIsland(), warpLocation, true, islandWorldResult -> {
                islandWorldResult.ifRight(Throwable::printStackTrace).ifLeft(unused -> {
                    trySignWarpBreakWorldLoaded(islandWarp, warpLocation, commandSender);
                });
            });
        } else {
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

        List<String> configSignWarp = new ArrayList<>(plugin.getSettings().getSignWarp());
        configSignWarp.replaceAll(line -> line.replace("{0}", islandWarp.getName()));
        String[] signLines = sign.getLines();

        for (int i = 0; i < signLines.length && i < configSignWarp.size(); ++i) {
            if (!signLines[i].equals(configSignWarp.get(i)))
                return;
        }

        // Detected warp sign
        signBlock.setType(Material.AIR);
        signBlock.getWorld().dropItemNaturally(warpLocation, new ItemStack(blockState.getType()));

        Message.DELETE_WARP_SIGN_BROKE.send(commandSender);
    }

}
