package com.bgsoftware.superiorskyblock.module.upgrades.type;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.reflection.ReflectMethod;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.commands.ISuperiorCommand;
import com.bgsoftware.superiorskyblock.core.EnumHelper;
import com.bgsoftware.superiorskyblock.core.ObjectsPools;
import com.bgsoftware.superiorskyblock.core.collections.AutoRemovalCollection;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminAddExperienceDrops;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminSetExperienceDrops;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ExperienceOrb;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExpEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityEvent;
import org.bukkit.event.entity.EntitySpawnEvent;
import org.bukkit.event.entity.ExpBottleEvent;
import org.bukkit.event.inventory.FurnaceExtractEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

public class UpgradeTypeExperienceDrops implements IUpgradeType {

    private static final ReflectMethod<Enum<?>> GET_SPAWN_REASON = new ReflectMethod<>(
            ExperienceOrb.class, "getSpawnReason");
    @Nullable
    private static final Material GRINDSTONE = EnumHelper.getEnum(Material.class, "GRINDSTONE");

    private final SuperiorSkyblockPlugin plugin;

    public UpgradeTypeExperienceDrops(SuperiorSkyblockPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<Listener> getListeners() {
        List<Listener> listeners = new LinkedList<>();

        if (canMultiplyDrops(SpawnReason.BLOCK_BREAK)) {
            listeners.add(new BlockBreakListener());
        }
        if (canMultiplyDrops(SpawnReason.BREED)) {
            checkEntityBreedListener().ifPresent(listeners::add);
            checkEntityFertilizeEggListener().ifPresent(listeners::add);
        }
        if (canMultiplyDrops(SpawnReason.ENTITY_DEATH)) {
            listeners.add(new EntityDeathListener());
        }
        if (canMultiplyDrops(SpawnReason.EXP_BOTTLE)) {
            listeners.add(new ExpBottleListener());
        }
        if (canMultiplyDrops(SpawnReason.FURNACE)) {
            listeners.add(new FurnaceExtractListener());
            listeners.add(new FurnaceBreakListener());
        }
        if (canMultiplyDrops(SpawnReason.FISHING)) {
            listeners.add(new PlayerFishListener());
        }
        if (canMultiplyDrops(SpawnReason.VILLAGER_TRADE)) {
            listeners.add(new VillagerTradeListener());
        }

        return listeners;
    }

    @Override
    public List<ISuperiorCommand> getCommands() {
        return Arrays.asList(new CmdAdminAddExperienceDrops(), new CmdAdminSetExperienceDrops());
    }

    private Optional<Listener> checkEntityBreedListener() {
        try {
            Class.forName("org.bukkit.event.entity.EntityBreedEvent");
            return Optional.of(new EntityBreedListener());
        } catch (ClassNotFoundException error) {
            return Optional.empty();
        }
    }

    private Optional<Listener> checkEntityFertilizeEggListener() {
        try {
            Class<?> eventClass = Class.forName("io.papermc.paper.event.entity.EntityFertilizeEggEvent");
            return Optional.of(new EntityFertilizeEggListener(eventClass.asSubclass(EntityEvent.class)));
        } catch (ClassNotFoundException error) {
            return Optional.empty();
        }
    }

    private <E extends Event> void tryMultipleExperience(E event,
                                                         GetLocationFunction<E> locationFunction,
                                                         ExperienceMultiplierConsumer<E> experienceConsumer) {
        Island island;
        try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
            island = plugin.getGrid().getIslandAt(locationFunction.apply(event, wrapper.getHandle()));
        }

        if (island == null) {
            return;
        }

        double experienceDropsMultiplier = island.getExperienceDropsMultiplier();

        if (experienceDropsMultiplier > 1) {
            experienceConsumer.apply(event, experienceDropsMultiplier);
        }
    }

    private interface ExperienceMultiplierConsumer<E extends Event> {

        void apply(E event, double multiplier);

    }

    private interface GetLocationFunction<E extends Event> {

        Location apply(E event, Location location);

    }

    private class BlockBreakListener implements Listener {

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onBlockBreak(BlockBreakEvent e) {
            if (e.getExpToDrop() == 0) {
                return;
            }

            tryMultipleExperience(e, (event, location) -> {
                return event.getBlock().getLocation(location);
            }, (event, multiplier) -> {
                event.setExpToDrop((int) Math.floor(event.getExpToDrop() * multiplier));
            });
        }

    }

    private class EntityBreedListener implements Listener {

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onEntityBreed(EntityBreedEvent e) {
            if (e.getExperience() == 0) {
                return;
            }

            tryMultipleExperience(e, (event, location) -> {
                return event.getEntity().getLocation(location);
            }, (event, multiplier) -> {
                event.setExperience((int) Math.floor(event.getExperience() * multiplier));
            });
        }

    }

    // Animals that lay eggs do not call EntityBreedEvent. Paper calls EntityFertilizeEggEvent for them instead.
    private class EntityFertilizeEggListener implements Listener {

        private final ReflectMethod<Integer> getExperience;
        private final ReflectMethod<Void> setExperience;

        EntityFertilizeEggListener(Class<? extends EntityEvent> eventClass) {
            this.getExperience = new ReflectMethod<>(eventClass, "getExperience");
            this.setExperience = new ReflectMethod<>(eventClass, "setExperience", int.class);
            plugin.getServer().getPluginManager().registerEvent(eventClass, this, EventPriority.HIGHEST,
                    (listener, event) -> onEntityFertilizeEgg((EntityEvent) event), plugin, true);
        }

        private void onEntityFertilizeEgg(EntityEvent e) {
            int experience = getExperience.invoke(e);

            if (experience == 0) {
                return;
            }

            tryMultipleExperience(e, (event, location) -> {
                return event.getEntity().getLocation(location);
            }, (event, multiplier) -> {
                setExperience.invoke(event, (int) Math.floor(experience * multiplier));
            });
        }

    }

    private class EntityDeathListener implements Listener {

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onEntityDeath(EntityDeathEvent e) {
            if (e.getDroppedExp() == 0 || e.getEntity() instanceof Player) {
                return;
            }

            tryMultipleExperience(e, (event, location) -> {
                return event.getEntity().getLocation(location);
            }, (event, multiplier) -> {
                event.setDroppedExp((int) Math.floor(event.getDroppedExp() * multiplier));
            });
        }

    }

    private class ExpBottleListener implements Listener {

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onExpBottle(ExpBottleEvent e) {
            if (e.getExperience() == 0) {
                return;
            }

            tryMultipleExperience(e, (event, location) -> {
                return event.getEntity().getLocation(location);
            }, (event, multiplier) -> {
                event.setExperience((int) Math.floor(event.getExperience() * multiplier));
            });
        }

    }

    private class FurnaceExtractListener implements Listener {

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onFurnaceExtract(FurnaceExtractEvent e) {
            if (e.getExpToDrop() == 0) {
                return;
            }

            tryMultipleExperience(e, (event, location) -> {
                return event.getBlock().getLocation(location);
            }, (event, multiplier) -> {
                event.setExpToDrop((int) Math.floor(event.getExpToDrop() * multiplier));
            });
        }

    }

    private class FurnaceBreakListener implements Listener {

        @EventHandler(priority = EventPriority.HIGHEST)
        public void onFurnaceBreak(BlockExpEvent e) {
            // BlockBreakEvent and FurnaceExtractEvent extend BlockExpEvent, and are handled by their own listeners.
            // Paper also calls BlockExpEvent for grindstones, which should not be multiplied.
            if (e.getClass() != BlockExpEvent.class || e.getExpToDrop() == 0 || e.getBlock().getType() == GRINDSTONE) {
                return;
            }

            tryMultipleExperience(e, (event, location) -> {
                return event.getBlock().getLocation(location);
            }, (event, multiplier) -> {
                event.setExpToDrop((int) Math.floor(event.getExpToDrop() * multiplier));
            });
        }

    }

    private class PlayerFishListener implements Listener {

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onPlayerFish(PlayerFishEvent e) {
            if (e.getExpToDrop() == 0 || !(e.getCaught() instanceof Item) ||
                    e.getState() != PlayerFishEvent.State.CAUGHT_FISH) {
                return;
            }

            tryMultipleExperience(e, (event, location) -> {
                return event.getCaught().getLocation(location);
            }, (event, multiplier) -> {
                event.setExpToDrop((int) Math.floor(event.getExpToDrop() * multiplier));
            });
        }

    }

    private class VillagerTradeListener implements Listener {

        private final Collection<Location> pendingVillagerTradeDrops = new LinkedList<>();
        // Some Paper versions call EntitySpawnEvent twice for the same experience orb.
        private final Collection<UUID> handledExperienceOrbs =
                AutoRemovalCollection.newHashSet(5L * 50, TimeUnit.MILLISECONDS);

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onEntitySpawn(EntitySpawnEvent e) {
            if (!(e.getEntity() instanceof ExperienceOrb)) {
                return;
            }

            ExperienceOrb experienceOrb = (ExperienceOrb) e.getEntity();

            Island island;
            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                Location location = experienceOrb.getLocation(wrapper.getHandle());

                if (!isVillagerTradeDrop(experienceOrb, location)) {
                    return;
                }

                island = plugin.getGrid().getIslandAt(location);
            }

            if (island == null) {
                return;
            }

            double experienceDropsMultiplier = island.getExperienceDropsMultiplier();

            if (experienceDropsMultiplier > 1 && handledExperienceOrbs.add(experienceOrb.getUniqueId())) {
                experienceOrb.setExperience((int) Math.floor(experienceOrb.getExperience() * experienceDropsMultiplier));
            }
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onInventoryClick(InventoryClickEvent e) {
            if (GET_SPAWN_REASON.isValid()) {
                return;
            }

            if (e.getClickedInventory() == null || e.getClickedInventory() != e.getView().getTopInventory()
                    || e.getClickedInventory().getType() != InventoryType.MERCHANT || e.getSlotType() != InventoryType.SlotType.RESULT) {
                return;
            }

            ItemStack itemStack = e.getCurrentItem();
            if (itemStack == null || itemStack.getType() == Material.AIR) {
                return;
            }

            InventoryHolder inventoryHolder = e.getView().getTopInventory().getHolder();
            if (!(inventoryHolder instanceof Entity)) {
                return;
            }

            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                Location location = ((Entity) inventoryHolder).getLocation(wrapper.getHandle());

                // The experience orb will spawn 0.5 blocks above the villager.
                location.add(0, 0.5, 0);

                // The trade is made right after this event, therefore the location is only relevant for the current tick.
                if (pendingVillagerTradeDrops.isEmpty()) {
                    BukkitExecutor.sync(pendingVillagerTradeDrops::clear);
                }

                pendingVillagerTradeDrops.add(location.clone());
            }
        }

        private boolean isVillagerTradeDrop(ExperienceOrb experienceOrb, Location location) {
            // Only Paper exposes the spawn reason of experience orbs.
            if (GET_SPAWN_REASON.isValid()) {
                return GET_SPAWN_REASON.invoke(experienceOrb).name().equals("VILLAGER_TRADE");
            }

            return hasNearbyLocation(pendingVillagerTradeDrops, location);
        }

        private boolean hasNearbyLocation(Collection<Location> locations, Location location) {
            // The experience orb may have a different pitch/yaw, so we cannot directly compare the locations.
            for (Location candidate : locations) {
                if (candidate.getWorld() != location.getWorld()) {
                    continue;
                }


                if (candidate.distanceSquared(location) <= 1.0E-6) {
                    return true;
                }
            }

            return false;
        }

    }

    private static boolean canMultiplyDrops(SpawnReason spawnReason) {
        EnumSet<SpawnReason> whitelistedSpawnReasons =
                BuiltinModules.UPGRADES.getConfiguration().getExperienceDropsWhitelistedSpawnReasons();
        EnumSet<SpawnReason> blacklistedSpawnReasons =
                BuiltinModules.UPGRADES.getConfiguration().getExperienceDropsBlacklistedSpawnReasons();

        if (whitelistedSpawnReasons.isEmpty() && blacklistedSpawnReasons.isEmpty()) {
            return true;
        }

        if (blacklistedSpawnReasons.contains(spawnReason)) {
            return false;
        }

        return whitelistedSpawnReasons.isEmpty() || whitelistedSpawnReasons.contains(spawnReason);
    }

    public enum SpawnReason {

        BLOCK_BREAK,
        BREED,
        ENTITY_DEATH,
        EXP_BOTTLE,
        FISHING,
        FURNACE,
        VILLAGER_TRADE

    }

}
