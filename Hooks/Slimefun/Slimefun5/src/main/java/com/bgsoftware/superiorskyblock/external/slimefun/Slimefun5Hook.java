package com.bgsoftware.superiorskyblock.external.slimefun;

import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import io.github.thebusybiscuit.slimefun5.api.events.AndroidMineEvent;
import io.github.thebusybiscuit.slimefun5.api.events.BlockPlacerPlaceEvent;
import io.github.thebusybiscuit.slimefun5.implementation.Slimefun;
import io.github.thebusybiscuit.slimefun5.libraries.dough.protection.Interaction;
import io.github.thebusybiscuit.slimefun5.libraries.dough.protection.ProtectionModule;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;

import java.util.function.Consumer;
import java.util.function.Predicate;

public class Slimefun5Hook {

    private Slimefun5Hook() {
    }

    public static void registerProtectionModule(Plugin plugin, PermissionCheck permissionCheck) {
        new ProtectionModuleImpl(plugin, permissionCheck).register();
    }

    public static void registerListeners(Plugin plugin, Predicate<Block> androidMineHandler,
                                         Consumer<Block> blockPlaceHandler) {
        plugin.getServer().getPluginManager().registerEvents(new AndroidMineListener(androidMineHandler), plugin);
        plugin.getServer().getPluginManager().registerEvents(new AutoPlacerPlaceListener(blockPlaceHandler), plugin);
    }

    private static class ProtectionModuleImpl implements ProtectionModule {

        private final Plugin plugin;
        private final PermissionCheck permissionCheck;

        ProtectionModuleImpl(Plugin plugin, PermissionCheck permissionCheck) {
            this.plugin = plugin;
            this.permissionCheck = permissionCheck;
        }

        @Override
        public void load() {
            // Do nothing.
        }

        @Override
        public Plugin getPlugin() {
            return plugin;
        }

        @Override
        public boolean hasPermission(OfflinePlayer offlinePlayer, Location location, Interaction interaction) {
            return permissionCheck.checkPermission(offlinePlayer, location, interaction.name());
        }

        void register() {
            BukkitExecutor.sync(() -> Slimefun.getProtectionManager().registerModule(
                    Bukkit.getServer().getPluginManager(), plugin.getName(), pl -> this), 2L);
        }

    }

    private static class AndroidMineListener implements Listener {

        private final Predicate<Block> androidMineHandler;

        AndroidMineListener(Predicate<Block> androidMineHandler) {
            this.androidMineHandler = androidMineHandler;
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onAndroidMiner(AndroidMineEvent e) {
            if (androidMineHandler.test(e.getBlock())) {
                e.setCancelled(true);
            }
        }

    }

    private static class AutoPlacerPlaceListener implements Listener {

        private final Consumer<Block> blockPlaceHandler;

        AutoPlacerPlaceListener(Consumer<Block> blockPlaceHandler) {
            this.blockPlaceHandler = blockPlaceHandler;
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onAutoPlacerPlaceBlock(BlockPlacerPlaceEvent e) {
            blockPlaceHandler.accept(e.getBlock());
        }

    }

    public interface PermissionCheck {

        boolean checkPermission(OfflinePlayer offlinePlayer, Location location, String permission);

    }

}
