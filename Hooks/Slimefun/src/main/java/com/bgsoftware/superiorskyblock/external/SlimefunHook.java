package com.bgsoftware.superiorskyblock.external;

import com.bgsoftware.common.reflection.ReflectMethod;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.events.IslandChunkResetEvent;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.IslandPrivilege;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.api.service.stackedblocks.InteractionResult;
import com.bgsoftware.superiorskyblock.api.service.stackedblocks.StackedBlocksInteractionService;
import com.bgsoftware.superiorskyblock.api.service.world.WorldRecordFlags;
import com.bgsoftware.superiorskyblock.api.service.world.WorldRecordService;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.LazyReference;
import com.bgsoftware.superiorskyblock.core.ObjectsPools;
import com.bgsoftware.superiorskyblock.core.key.ConstantKeys;
import com.bgsoftware.superiorskyblock.core.key.category.BuiltinKeyCategories;
import com.bgsoftware.superiorskyblock.core.logging.Debug;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.external.slimefun.ProtectionModule_Dev999;
import com.bgsoftware.superiorskyblock.external.slimefun.ProtectionModule_RC13;
import com.bgsoftware.superiorskyblock.external.slimefun.Slimefun5Hook;
import com.bgsoftware.superiorskyblock.island.flag.IslandFlags;
import com.bgsoftware.superiorskyblock.service.region.ProtectionHelper;
import com.bgsoftware.superiorskyblock.service.stackedblocks.StackedBlocksServiceHelper;
import io.github.thebusybiscuit.slimefun4.api.events.AndroidMineEvent;
import io.github.thebusybiscuit.slimefun4.api.events.BlockPlacerPlaceEvent;
import io.github.thebusybiscuit.slimefun4.implementation.SlimefunPlugin;
import me.mrCookieSlime.Slimefun.api.BlockStorage;
import me.mrCookieSlime.Slimefun.cscorelib2.protection.ProtectableAction;
import me.mrCookieSlime.Slimefun.cscorelib2.protection.ProtectionModule;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.Collections;
import java.util.List;

public class SlimefunHook {

    @WorldRecordFlags
    private static final int REGULAR_RECORD_FLAGS = WorldRecordFlags.SAVE_BLOCK_COUNT | WorldRecordFlags.DIRTY_CHUNKS;

    private static final ReflectMethod<Void> BLOCK_STORAGE_CLEAR_ALL_BLOCK_INFO_AT_CHUNK_METHOD = new ReflectMethod<>(
            BlockStorage.class, "clearAllBlockInfoAtChunk", World.class, int.class, int.class, boolean.class);

    private static final LazyReference<WorldRecordService> worldRecordService = new LazyReference<WorldRecordService>() {
        @Override
        protected WorldRecordService create() {
            return plugin.getServices().getService(WorldRecordService.class);
        }
    };
    private static final LazyReference<StackedBlocksInteractionService> stackedBlocksInteractionService = new LazyReference<StackedBlocksInteractionService>() {
        @Override
        protected StackedBlocksInteractionService create() {
            return plugin.getServices().getService(StackedBlocksInteractionService.class);
        }
    };
    private static SuperiorSkyblockPlugin plugin;
    // Slimefun has no way to unregister a protection module, so it must be registered only once,
    // even when the hooks are registered again (e.g. on /is admin reload).
    private static boolean protectionModuleRegistered = false;

    public static void register(SuperiorSkyblockPlugin plugin) {
        SlimefunHook.plugin = plugin;

        // Slimefun5 is checked first, as it may ship compatibility classes of Slimefun4.
        boolean isSlimefun5 = isClassLoaded("io.github.thebusybiscuit.slimefun5.implementation.Slimefun");

        if (!protectionModuleRegistered) {
            protectionModuleRegistered = true;
            if (isSlimefun5) {
                Slimefun5Hook.registerProtectionModule(plugin, SlimefunHook::checkPermission);
            } else if (isClassLoaded("me.mrCookieSlime.Slimefun.SlimefunPlugin")) {
                ProtectionModule_RC13.register(plugin, SlimefunHook::checkPermission);
            } else if (isClassLoaded("io.github.thebusybiscuit.slimefun4.libraries.dough.protection.ProtectionModule")) {
                ProtectionModule_Dev999.register(plugin, SlimefunHook::checkPermission);
            } else if (isClassLoaded("io.github.thebusybiscuit.slimefun4.implementation.SlimefunPlugin")) {
                // Dev 744 version, which is the one we use here.
                new ProtectionModuleImpl(plugin).register();
            } else {
                protectionModuleRegistered = false;
            }
        }

        if (isSlimefun5) {
            Slimefun5Hook.registerListeners(plugin, SlimefunHook::onSlimefunAndroidMine,
                    SlimefunHook::onSlimefunBlockPlace);
        } else {
            if (isClassLoaded("io.github.thebusybiscuit.slimefun4.api.events.AndroidMineEvent"))
                plugin.getServer().getPluginManager().registerEvents(new AndroidMineListener(), plugin);

            if (isClassLoaded("io.github.thebusybiscuit.slimefun4.api.events.BlockPlacerPlaceEvent"))
                plugin.getServer().getPluginManager().registerEvents(new AutoPlacerPlaceListener(), plugin);
        }

        if (BLOCK_STORAGE_CLEAR_ALL_BLOCK_INFO_AT_CHUNK_METHOD.isValid())
            plugin.getServer().getPluginManager().registerEvents(new ChunkWipeListener(), plugin);
    }

    private static boolean isClassLoaded(String clazz) {
        try {
            Class.forName(clazz);
            return true;
        } catch (ClassNotFoundException error) {
            return false;
        }
    }

    private static boolean checkPermission(OfflinePlayer offlinePlayer, Location location, String protectableAction) {
        if (!plugin.getGrid().isIslandsWorld(location.getWorld())) {
            return true;
        }

        Island island = plugin.getGrid().getIslandAt(location);

        if (island == null) {
            return false;
        }

        SuperiorPlayer superiorPlayer = plugin.getPlayers().getSuperiorPlayer(offlinePlayer.getUniqueId());

        if (protectableAction.equals("PVP") || protectableAction.equals("ATTACK_PLAYER")) {
            return island.hasSettingsEnabled(IslandFlags.PVP);
        }

        List<IslandPrivilege> islandPrivileges;
        switch (protectableAction) {
            case "ACCESS_INVENTORIES":
            case "INTERACT_BLOCK": {
                islandPrivileges = ProtectionHelper.getBlockInteractPrivileges(ConstantKeys.CHEST);
                break;
            }
            case "PLACE_BLOCK": {
                IslandPrivilege placePrivilege = plugin.getSettings().getBlockCategoriesMapping()
                        .getCategoryByKey(BuiltinKeyCategories.ALL).getRequiredPrivilege(KeyCategory.Action.PLACE);
                islandPrivileges = placePrivilege == null ? Collections.emptyList() : Collections.singletonList(placePrivilege);
                break;
            }
            default: {
                IslandPrivilege breakPrivilege = plugin.getSettings().getBlockCategoriesMapping()
                        .getCategoryByKey(BuiltinKeyCategories.ALL).getRequiredPrivilege(KeyCategory.Action.BREAK);
                islandPrivileges = breakPrivilege == null ? Collections.emptyList() : Collections.singletonList(breakPrivilege);
                break;
            }
        }

        for (IslandPrivilege islandPrivilege : islandPrivileges) {
            if (!island.hasPermission(superiorPlayer, islandPrivilege)) {
                return false;
            }
        }

        return true;
    }

    private static boolean onSlimefunAndroidMine(Block block) {
        try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
            Log.debug(Debug.BLOCK_BREAK, block.getLocation(wrapper.getHandle()), block.getType());
        }

        InteractionResult interactionResult = stackedBlocksInteractionService.get()
                .handleStackedBlockBreak(block, null);
        if (StackedBlocksServiceHelper.shouldCancelOriginalEvent(interactionResult)) {
            return true;
        }

        worldRecordService.get().recordBlockBreak(block, REGULAR_RECORD_FLAGS);
        return false;
    }

    private static void onSlimefunBlockPlace(Block block) {
        worldRecordService.get().recordBlockPlace(block, 1, null, REGULAR_RECORD_FLAGS);
    }

    private static class AndroidMineListener implements Listener {

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onAndroidMiner(AndroidMineEvent e) {
            if (onSlimefunAndroidMine(e.getBlock())) {
                e.setCancelled(true);
            }
        }

    }

    private static class AutoPlacerPlaceListener implements Listener {

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onAutoPlacerPlaceBlock(BlockPlacerPlaceEvent e) {
            onSlimefunBlockPlace(e.getBlock());
        }

    }

    private static class ChunkWipeListener implements Listener {

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onChunkWipe(IslandChunkResetEvent e) {
            BukkitExecutor.async(() -> {
                // Might be unsafe to call async. Should fix:
                // https://github.com/BG-Software-LLC/SuperiorSkyblock2/issues/2474
                BLOCK_STORAGE_CLEAR_ALL_BLOCK_INFO_AT_CHUNK_METHOD.invoke(null, e.getWorld(), e.getChunkX(), e.getChunkZ(), true);
            });
        }

    }

    private static class ProtectionModuleImpl implements ProtectionModule {

        private final Plugin plugin;

        ProtectionModuleImpl(Plugin plugin) {
            this.plugin = plugin;
        }

        @Override
        public void load() {

        }

        @Override
        public Plugin getPlugin() {
            return plugin;
        }

        @Override
        public boolean hasPermission(OfflinePlayer offlinePlayer, Location location, ProtectableAction protectableAction) {
            return checkPermission(offlinePlayer, location, protectableAction.name());
        }

        void register() {
            SlimefunPlugin.getProtectionManager().registerModule(Bukkit.getServer(), plugin.getName(), pl -> this);
        }
    }

}
