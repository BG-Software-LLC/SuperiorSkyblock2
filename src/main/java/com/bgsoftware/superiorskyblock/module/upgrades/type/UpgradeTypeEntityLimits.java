package com.bgsoftware.superiorskyblock.module.upgrades.type;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.key.Key;
import com.bgsoftware.superiorskyblock.api.key.KeyCategory;
import com.bgsoftware.superiorskyblock.commands.ISuperiorCommand;
import com.bgsoftware.superiorskyblock.core.EnumHelper;
import com.bgsoftware.superiorskyblock.core.Materials;
import com.bgsoftware.superiorskyblock.core.ObjectsPools;
import com.bgsoftware.superiorskyblock.core.PlayerHand;
import com.bgsoftware.superiorskyblock.core.collections.AutoRemovalMap;
import com.bgsoftware.superiorskyblock.core.collections.CollectionsFactory;
import com.bgsoftware.superiorskyblock.core.collections.Location2ObjectMap;
import com.bgsoftware.superiorskyblock.core.collections.view.Int2ObjectMapView;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.key.Keys;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminAddEntityCategoryLimit;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminAddEntityLimit;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminRemoveEntityCategoryLimit;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminRemoveEntityLimit;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminSetEntityCategoryLimit;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminSetEntityLimit;
import com.bgsoftware.superiorskyblock.world.BukkitEntities;
import com.bgsoftware.superiorskyblock.world.BukkitItems;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Animals;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityBreedEvent;
import org.bukkit.event.hanging.HangingPlaceEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.vehicle.VehicleCreateEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.lang.ref.WeakReference;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

public class UpgradeTypeEntityLimits implements IUpgradeType {

    @Nullable
    private static final Material GOLDEN_DANDELION_TYPE = EnumHelper.getEnum(Material.class, "GOLDEN_DANDELION");

    private final Map<EntityType, SpawningPlayerData> entityBreederPlayers = AutoRemovalMap.newHashMap(2, TimeUnit.SECONDS);
    private final Map<Location, SpawningPlayerData> vehiclesOwners = AutoRemovalMap.newMap(2, TimeUnit.SECONDS, Location2ObjectMap::new);
    private final Map<EntityType, SpawningPlayerData> spawnEggPlayers = AutoRemovalMap.newHashMap(2, TimeUnit.SECONDS);

    private final SuperiorSkyblockPlugin plugin;

    public UpgradeTypeEntityLimits(SuperiorSkyblockPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public List<Listener> getListeners() {
        List<Listener> listeners = new LinkedList<>();

        listeners.add(new EntityLimitsListener());

        checkEntityBreedListener().ifPresent(listeners::add);
        checkEntityPlaceListener().ifPresent(listeners::add);

        return listeners;
    }

    @Override
    public List<ISuperiorCommand> getCommands() {
        return Arrays.asList(new CmdAdminAddEntityCategoryLimit(), new CmdAdminAddEntityLimit(),
                new CmdAdminRemoveEntityCategoryLimit(), new CmdAdminRemoveEntityLimit(),
                new CmdAdminSetEntityCategoryLimit(), new CmdAdminSetEntityLimit());
    }

    private Optional<Listener> checkEntityBreedListener() {
        try {
            Class.forName("org.bukkit.event.entity.EntityBreedEvent");
            return Optional.of(new EntityLimitsBreedListener());
        } catch (ClassNotFoundException error) {
            return Optional.empty();
        }
    }

    private Optional<Listener> checkEntityPlaceListener() {
        try {
            Class.forName("org.bukkit.event.entity.EntityPlaceEvent");
            return Optional.of(new EntityLimitsPlaceListener());
        } catch (ClassNotFoundException error) {
            return Optional.empty();
        }
    }

    private boolean hasReachedLimit(Island island, @Nullable Player player, Key entityKey) {
        if (island.hasReachedEntityLimit(entityKey).join()) {
            if (player != null) {
                KeyCategory entityCategory = getReachedEntityCategory(island, entityKey);
                if (entityCategory != null) {
                    Message.REACHED_ENTITY_CATEGORY_LIMIT.send(player, Formatters.CAPITALIZED_FORMATTER.format(entityCategory.getName()));
                } else {
                    Message.REACHED_ENTITY_LIMIT.send(player, Formatters.CAPITALIZED_FORMATTER.format(entityKey.toString()));
                }
            }

            return true;
        }

        return false;
    }

    @Nullable
    private KeyCategory getReachedEntityCategory(Island island, Key entityKey) {
        for (KeyCategory entityCategory : plugin.getSettings().getEntityCategoriesMapping().getCategories(entityKey)) {
            int categoryLimit = island.getEntityCategoryLimit(entityCategory);
            if (categoryLimit >= 0 && island.getEntitiesTracker().getEntityCategoryCount(entityCategory) >= categoryLimit)
                return entityCategory;
        }

        return null;
    }

    private class EntityLimitsListener implements Listener {


        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onEntitySpawn(CreatureSpawnEvent e) {
            Entity entity = e.getEntity();
            EntityType entityType = entity.getType();

            if (BukkitEntities.canBypassEntityLimit(entity) || !BukkitEntities.canHaveLimit(entityType))
                return;

            Island island = plugin.getGrid().getIslandAt(e.getLocation());

            if (island == null)
                return;

            SpawningPlayerData spawningPlayerData = getSpawningPlayerFromSpawnEvent(e);
            Player player = spawningPlayerData == null ? null : spawningPlayerData.player.get();
            boolean playerIsOnline = player != null && player.isOnline();

            boolean hasReachedLimit = hasReachedLimit(island, playerIsOnline ? player : null, Keys.of(entity));

            if (hasReachedLimit) {
                e.setCancelled(true);
                if (playerIsOnline) {
                    List<ItemStack> itemsToGiveBack = spawningPlayerData.itemStacks;
                    try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                        Location location = player.getLocation(wrapper.getHandle());
                        PlayerInventory inventory = player.getInventory();
                        for (ItemStack itemStack : itemsToGiveBack) {
                            BukkitItems.addItem(itemStack, inventory, location);
                        }
                    }
                }
            }
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onHangingPlace(HangingPlaceEvent e) {
            Entity entity = e.getEntity();
            EntityType entityType = entity.getType();

            if (BukkitEntities.canBypassEntityLimit(entity) || !BukkitEntities.canHaveLimit(entityType))
                return;

            Island island;
            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                island = plugin.getGrid().getIslandAt(entity.getLocation(wrapper.getHandle()));
            }

            if (island == null)
                return;

            boolean hasReachedLimit = hasReachedLimit(island, e.getPlayer(), Keys.of(entity));

            if (hasReachedLimit) {
                e.setCancelled(true);
            }
        }

        @EventHandler
        public void onVehicleSpawn(PlayerInteractEvent e) {
            if (e.getAction() != Action.RIGHT_CLICK_BLOCK)
                return;

            PlayerHand playerHand = BukkitItems.getHand(e);
            if (playerHand != PlayerHand.MAIN_HAND)
                return;

            ItemStack handItem = BukkitItems.getHandItem(e.getPlayer(), playerHand);
            if (handItem == null)
                return;

            Material handType = handItem.getType();

            // Check if minecart or boat
            boolean isMinecart = Materials.isRail(e.getClickedBlock().getType()) && Materials.isMinecart(handType);
            boolean isBoat = Materials.isBoat(handType);
            if (!isMinecart && !isBoat)
                return;

            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                Location blockLocation = e.getClickedBlock().getLocation(wrapper.getHandle());
                Island island = plugin.getGrid().getIslandAt(blockLocation);

                if (island == null)
                    return;

                Location futureEntitySpawnLocation = isMinecart ? blockLocation :
                        blockLocation.add(0, 1, 0);

                vehiclesOwners.put(futureEntitySpawnLocation, new SpawningPlayerData(e.getPlayer()));
            }
        }

        @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
        public void onVehicleSpawn(VehicleCreateEvent e) {
            Entity entity = e.getVehicle();
            EntityType entityType = entity.getType();

            if (BukkitEntities.canBypassEntityLimit(entity) || !BukkitEntities.canHaveLimit(entityType))
                return;

            Island island;
            SpawningPlayerData vehicleOwnerData;

            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                Location entityLocation = entity.getLocation(wrapper.getHandle());
                island = plugin.getGrid().getIslandAt(entityLocation);

                if (island == null)
                    return;

                vehicleOwnerData = vehiclesOwners.remove(entityLocation);
            }

            Player player = vehicleOwnerData == null ? null : vehicleOwnerData.player.get();
            boolean playerIsOnline = player != null && player.isOnline();

            boolean hasReachedLimit = hasReachedLimit(island, playerIsOnline ? player : null, Keys.of(entity));

            if (hasReachedLimit) {
                entity.remove();
            }
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onSpawnEggUse(PlayerInteractEvent e) {
            if (e.getAction() != Action.RIGHT_CLICK_BLOCK || e.getItem() == null)
                return;

            PlayerHand usedHand = BukkitItems.getHand(e);
            ItemStack usedItem = BukkitItems.getHandItem(e.getPlayer(), usedHand);
            EntityType spawnEggEntityType = usedItem == null ? EntityType.UNKNOWN :
                    usedItem.getType() == Material.ARMOR_STAND ? EntityType.ARMOR_STAND :
                            BukkitItems.getEntityType(usedItem);

            if (spawnEggEntityType == EntityType.UNKNOWN || !BukkitEntities.canHaveLimit(spawnEggEntityType))
                return;

            Island island;
            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                island = plugin.getGrid().getIslandAt(e.getClickedBlock().getLocation(wrapper.getHandle()));
            }
            if (island == null)
                return;

            spawnEggPlayers.put(spawnEggEntityType, new SpawningPlayerData(e.getPlayer()));
        }

        @Nullable
        private SpawningPlayerData getSpawningPlayerFromSpawnEvent(CreatureSpawnEvent event) {
            EntityType entityType = event.getEntityType();

            if (entityType == EntityType.ARMOR_STAND) {
                return spawnEggPlayers.remove(entityType);
            }

            switch (event.getSpawnReason()) {
                case SPAWNER_EGG:
                    return spawnEggPlayers.remove(entityType);
                case BREEDING:
                    return entityBreederPlayers.remove(entityType);
            }

            return null;
        }

    }

    private class EntityLimitsPlaceListener implements Listener {

        @Nullable
        private final EntityType CUSHION_TYPE = EnumHelper.getEnum(EntityType.class, "CUSHION");

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onEntityPlace(org.bukkit.event.entity.EntityPlaceEvent e) {
            Entity entity = e.getEntity();
            EntityType entityType = entity.getType();

            if (entityType != CUSHION_TYPE || BukkitEntities.canBypassEntityLimit(entity)
                    || !BukkitEntities.canHaveLimit(entityType)) {
                return;
            }

            Island island;
            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                island = plugin.getGrid().getIslandAt(entity.getLocation(wrapper.getHandle()));
            }

            if (island == null) {
                return;
            }

            boolean hasReachedLimit = hasReachedLimit(island, e.getPlayer(), Keys.of(entity));

            if (hasReachedLimit) {
                entity.remove();
            }
        }

    }

    private class EntityLimitsBreedListener implements Listener {

        private final Int2ObjectMapView<ItemStack> trackedBreedItems = CollectionsFactory.createInt2ObjectArrayMap();

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onEntityBreed(EntityBreedEvent e) {
            Entity child = e.getEntity();
            EntityType childEntityType = child.getType();

            if (!(e.getBreeder() instanceof Player) || !BukkitEntities.canHaveLimit(childEntityType))
                return;

            Island island;
            try (ObjectsPools.Wrapper<Location> wrapper = ObjectsPools.LOCATION.obtain()) {
                island = plugin.getGrid().getIslandAt(child.getLocation(wrapper.getHandle()));
            }

            if (island == null)
                return;

            ItemStack fatherBreedItem = trackedBreedItems.remove(e.getFather().getEntityId());
            ItemStack motherBreedItem = e.getFather().equals(e.getMother()) ? null :
                    trackedBreedItems.remove(e.getMother().getEntityId());

            entityBreederPlayers.put(childEntityType, new SpawningPlayerData((Player) e.getBreeder(), fatherBreedItem, motherBreedItem));
        }

        @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
        public void onEntityFeed(PlayerInteractAtEntityEvent e) {
            if (!(e.getRightClicked() instanceof Animals))
                return;

            PlayerHand usedHand = BukkitItems.getHand(e);
            ItemStack usedItem = BukkitItems.getHandItem(e.getPlayer(), usedHand);

            if (usedItem == null || (usedItem.getType() != GOLDEN_DANDELION_TYPE &&
                    !plugin.getNMSEntities().isAnimalFood(usedItem, (Animals) e.getRightClicked())))
                return;

            // We want to calculate the amount of items consumed by breeding this animal.
            // We do that by checking the held item one tick later, and subtracting the
            // amount after 1 tick of the item from the original amount.
            int mainHandSlot = e.getPlayer().getInventory().getHeldItemSlot();
            int originalAmount = usedItem.getAmount();
            ItemStack breedItem = usedItem.clone();

            BukkitExecutor.sync(() -> {
                ItemStack inventoryItem = usedHand == PlayerHand.MAIN_HAND ?
                        e.getPlayer().getInventory().getItem(mainHandSlot) :
                        BukkitItems.getHandItem(e.getPlayer(), PlayerHand.OFF_HAND);

                boolean isInventoryItemEmpty = inventoryItem == null || inventoryItem.getType() == Material.AIR;

                if (!isInventoryItemEmpty && !inventoryItem.isSimilar(usedItem))
                    return;

                int currAmount = isInventoryItemEmpty ? 0 : inventoryItem.getAmount();

                int consumedAmount = originalAmount - currAmount;
                if (consumedAmount <= 0)
                    return;

                breedItem.setAmount(consumedAmount);
                trackedBreedItems.put(e.getRightClicked().getEntityId(), breedItem);
            }, 5L);
        }

    }

    private static class SpawningPlayerData {

        private final WeakReference<Player> player;
        private final List<ItemStack> itemStacks = new LinkedList<>();

        SpawningPlayerData(Player player) {
            this(player, (ItemStack) null);
        }

        SpawningPlayerData(Player player, @Nullable ItemStack itemStack) {
            this.player = new WeakReference<>(player);
            addItem(itemStack);
        }

        SpawningPlayerData(Player player, ItemStack... itemStacks) {
            this.player = new WeakReference<>(player);
            for (ItemStack itemStack : itemStacks)
                addItem(itemStack);
        }

        private void addItem(@Nullable ItemStack itemStack) {
            if (itemStack != null && itemStack.getType() != Material.AIR && itemStack.getAmount() > 0)
                this.itemStacks.add(itemStack);
        }

    }

}
