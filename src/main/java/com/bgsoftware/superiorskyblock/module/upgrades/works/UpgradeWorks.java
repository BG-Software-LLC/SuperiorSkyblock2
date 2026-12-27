package com.bgsoftware.superiorskyblock.module.upgrades.works;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.events.IslandUpgradeEvent;
import com.bgsoftware.superiorskyblock.api.hooks.EconomyProvider;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.persistence.IPersistentDataHolder;
import com.bgsoftware.superiorskyblock.api.persistence.PersistentDataType;
import com.bgsoftware.superiorskyblock.api.service.placeholders.PlaceholdersService;
import com.bgsoftware.superiorskyblock.api.upgrades.Upgrade;
import com.bgsoftware.superiorskyblock.api.upgrades.UpgradeLevel;
import com.bgsoftware.superiorskyblock.api.upgrades.cost.UpgradeCost;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.GameSoundImpl;
import com.bgsoftware.superiorskyblock.core.LazyReference;
import com.bgsoftware.superiorskyblock.core.events.args.PluginEventArgs;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEvent;
import com.bgsoftware.superiorskyblock.core.events.plugin.PluginEventsFactory;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.IslandUtils;
import com.bgsoftware.superiorskyblock.island.bank.SIslandBank;
import com.bgsoftware.superiorskyblock.island.privilege.IslandPrivileges;
import com.bgsoftware.superiorskyblock.island.upgrade.SUpgradeLevel;
import com.bgsoftware.superiorskyblock.island.upgrade.cost.VaultUpgradeCost;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.bank.BankModule;
import com.bgsoftware.superiorskyblock.module.bank.BankTier;
import com.bgsoftware.superiorskyblock.module.upgrades.UpgradesModule;
import com.bgsoftware.superiorskyblock.player.PlayerNames;
import com.bgsoftware.superiorskyblock.player.SuperiorNPCPlayer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.scheduler.BukkitTask;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Every upgrade that players buy goes through this class, the tiers of the bank included.
 * The works are saved in the persistent data of the islands. Changes must be done from the main thread.
 */
public class UpgradeWorks {

    /**
     * The id of the bank, as it isn't a real upgrade.
     */
    public static final String BANK_ID = "island-bank";

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();
    private static final LazyReference<PlaceholdersService> placeholdersService = new LazyReference<PlaceholdersService>() {
        @Override
        protected PlaceholdersService create() {
            return plugin.getServices().getService(PlaceholdersService.class);
        }
    };

    private static final String WORKS_KEY = "ssb_upgrade_works";
    private static final String KEPT_ITEMS_KEY = "ssb_upgrade_kept_items";
    private static final String BYPASS_PERMISSION = "superior.admin.upgrades.bypass";
    private static final String SLOTS_PERMISSION = "superior.island.upgrades.slots.";
    private static final int KEPT_ITEMS_INTERVAL = 5;

    // The menus read it from other threads, so the lists are never modified.
    private final Map<UUID, List<UpgradeWork>> works = new ConcurrentHashMap<>();
    private final Map<String, String> displayNames = new ConcurrentHashMap<>();
    @Nullable
    private BukkitTask timer;
    private int ticks = 0;

    /* LIFECYCLE */

    public void start() {
        stop();

        for (Island island : plugin.getGrid().getIslands()) {
            byte[] data = getData(island, WORKS_KEY);
            if (data == null)
                continue;
            try {
                List<UpgradeWork> islandWorks = UpgradeWork.deserialize(data);
                if (!islandWorks.isEmpty())
                    this.works.put(island.getUniqueId(), Collections.unmodifiableList(islandWorks));
            } catch (Exception error) {
                Log.error(error, "Couldn't load the upgrades in progress of the island ", island.getUniqueId(), ":");
            }
        }

        this.timer = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L, 20L);
    }

    public void stop() {
        if (this.timer != null)
            this.timer.cancel();
        this.timer = null;
        this.works.clear();
    }

    void tick() {
        UpgradesModule.Configuration configuration = BuiltinModules.UPGRADES.getConfiguration();
        long currentTime = System.currentTimeMillis();

        for (Map.Entry<UUID, List<UpgradeWork>> entry : new ArrayList<>(this.works.entrySet())) {
            Island island = plugin.getGrid().getIslandByUUID(entry.getKey());

            if (island == null) {
                this.works.remove(entry.getKey());
                if (configuration.isRefundOnDisband())
                    entry.getValue().forEach(this::refund);
                continue;
            }

            for (UpgradeWork work : entry.getValue()) {
                if (work.getEndTime() <= currentTime) {
                    complete(island, work);
                } else if (configuration.isCancelWhenPayerLeaves() &&
                        !island.isMember(plugin.getPlayers().getSuperiorPlayer(work.getPayer()))) {
                    cancel(island, work.getUpgrade(), true);
                }
            }
        }

        if (++this.ticks % KEPT_ITEMS_INTERVAL == 0) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                SuperiorPlayer superiorPlayer = plugin.getPlayers().getSuperiorPlayer(player);
                if (!(superiorPlayer instanceof SuperiorNPCPlayer))
                    giveKeptItems(superiorPlayer, player);
            }
        }

        if (!this.works.isEmpty() && Menus.MENU_ISLAND_UPGRADES != null)
            Menus.MENU_ISLAND_UPGRADES.updateWorks();
    }

    /* INFORMATION */

    public List<UpgradeWork> getWorks(Island island) {
        return this.works.getOrDefault(island.getUniqueId(), Collections.emptyList());
    }

    @Nullable
    public UpgradeWork getWork(Island island, String id) {
        for (UpgradeWork work : getWorks(island)) {
            if (work.getUpgrade().equalsIgnoreCase(id))
                return work;
        }
        return null;
    }

    /**
     * The names of the upgrades for the messages, which are the names of their items in the menu.
     */
    public void setDisplayNames(Map<String, String> displayNames) {
        this.displayNames.clear();
        this.displayNames.putAll(displayNames);
    }

    public String getDisplayName(String id) {
        return this.displayNames.getOrDefault(id, id);
    }

    public boolean canUseCommands(SuperiorPlayer superiorPlayer) {
        return BuiltinModules.UPGRADES.getConfiguration().isPlayerCommands() || superiorPlayer.hasPermission(BYPASS_PERMISSION);
    }

    /**
     * The amount of works an island can have at the same time when this player starts them.
     */
    public int getMaxWorks(SuperiorPlayer superiorPlayer) {
        int maxWorks = BuiltinModules.UPGRADES.getConfiguration().getMaxWorks();

        Player player = superiorPlayer.asPlayer();
        if (player == null)
            return maxWorks;

        for (PermissionAttachmentInfo permission : player.getEffectivePermissions()) {
            String name = permission.getPermission().toLowerCase(Locale.ENGLISH);
            if (permission.getValue() && name.startsWith(SLOTS_PERMISSION)) {
                try {
                    maxWorks = Math.max(maxWorks, Integer.parseInt(name.substring(SLOTS_PERMISSION.length())));
                } catch (NumberFormatException ignored) {
                    // Not a number, such as a wildcard.
                }
            }
        }

        return maxWorks;
    }

    /**
     * @return The offer, or null if there is no such upgrade.
     */
    @Nullable
    public UpgradeOffer getOffer(Island island, String id) {
        if (id.equalsIgnoreCase(BANK_ID)) {
            if (!BuiltinModules.BANK.isEnabled())
                return null;

            BankTier nextTier = BuiltinModules.BANK.getConfiguration().getNextTier(island.getIslandBank().getTier());
            return nextTier == null ?
                    new UpgradeOffer(BANK_ID, island.getIslandBank().getTier(), null, Collections.emptyList(),
                            LevelRequirements.EMPTY, null, null) :
                    new UpgradeOffer(BANK_ID, island.getIslandBank().getTier(), nextTier.getId(),
                            Collections.singletonList(new BankUpgradeCost(nextTier.getUpgradeCost())),
                            nextTier.getRequirements(), null, null);
        }

        Upgrade upgrade = plugin.getUpgrades().getUpgrade(id);
        if (upgrade == null)
            return null;

        UpgradeLevel currentLevel = island.getUpgradeLevel(upgrade);
        // Upgrades return a default level instead of null when a level doesn't exist.
        UpgradeLevel nextLevel = upgrade.getUpgradeLevel(currentLevel.getLevel() + 1);
        if (nextLevel != null && nextLevel.getLevel() != currentLevel.getLevel() + 1)
            nextLevel = null;

        return new UpgradeOffer(upgrade.getName(), String.valueOf(currentLevel.getLevel()),
                nextLevel == null ? null : String.valueOf(nextLevel.getLevel()), currentLevel.getCosts(),
                ((SUpgradeLevel) currentLevel).getWorksRequirements(), upgrade, nextLevel);
    }

    /* START */

    /**
     * Checks if a player can start an upgrade. The player is told why when they can't.
     */
    public boolean canStart(Island island, SuperiorPlayer superiorPlayer, String id) {
        UpgradeOffer offer = checkOffer(island, superiorPlayer, id);
        return offer != null && checkCosts(superiorPlayer, offer.getCosts(), offer.getRequirements().getItems());
    }

    /**
     * Pays for an upgrade and starts its works, or gives it immediately if it has no duration.
     *
     * @return Whether the player paid. If not, they were told why.
     */
    public boolean start(Island island, SuperiorPlayer superiorPlayer, String id) {
        UpgradeOffer offer = checkOffer(island, superiorPlayer, id);
        if (offer == null)
            return false;

        List<UpgradeCost> costs = offer.getCosts();
        List<String> commands = Collections.emptyList();

        if (offer.getUpgrade() != null) {
            PluginEvent<PluginEventArgs.IslandUpgrade> event = PluginEventsFactory.callIslandUpgradeEvent(
                    island, superiorPlayer, offer.getUpgrade(), island.getUpgradeLevel(offer.getUpgrade()),
                    offer.getNextUpgradeLevel(), IslandUpgradeEvent.Cause.PLAYER_RANKUP);
            if (event.isCancelled())
                return false;
            costs = event.getArgs().upgradeCosts;
            commands = event.getArgs().commands;
        }

        List<ItemCost> items = offer.getRequirements().getItems();
        if (!checkCosts(superiorPlayer, costs, items))
            return false;

        Player player = superiorPlayer.asPlayer();

        // The items are easier to give back than the money, so they are taken first.
        ItemCost missingItem = ItemCost.take(player.getInventory(), items);
        if (missingItem != null) {
            sendMissingItem(superiorPlayer, player, missingItem);
            return false;
        }

        String paymentFailure;
        try {
            paymentFailure = pay(island, superiorPlayer, costs);
        } catch (Throwable error) {
            Log.error(error, "An unexpected error occurred while ", superiorPlayer.getName(), " was paying for an upgrade:");
            paymentFailure = "Internal error";
        }

        if (paymentFailure != null) {
            giveItems(superiorPlayer, items);
            Message.DEPOSIT_ERROR.send(superiorPlayer, paymentFailure);
            return false;
        }

        long currentTime = System.currentTimeMillis();
        long duration = offer.getRequirements().getDuration();
        BigDecimal money = costs.stream().filter(cost -> cost instanceof VaultUpgradeCost || cost instanceof BankUpgradeCost)
                .map(UpgradeCost::getCost).reduce(BigDecimal.ZERO, BigDecimal::add);
        UpgradeWork work = new UpgradeWork(offer.getId(), offer.getNextLevel(), currentTime, currentTime + duration,
                superiorPlayer.getUniqueId(), superiorPlayer.getName(), money, items, commands);

        if (duration <= 0) {
            apply(island, work);
            return true;
        }

        List<UpgradeWork> islandWorks = new ArrayList<>(getWorks(island));
        islandWorks.add(work);
        setWorks(island, islandWorks);

        IslandUtils.sendMessage(island, Message.UPGRADE_WORKS_STARTED, Collections.emptyList(), PlayerNames.display(superiorPlayer),
                getDisplayName(work.getUpgrade()), work.getLevel(),
                Formatters.TIME_FORMATTER.format(Duration.ofMillis(duration), superiorPlayer.getUserLocale()));

        return true;
    }

    @Nullable
    private UpgradeOffer checkOffer(Island island, SuperiorPlayer superiorPlayer, String id) {
        if (!superiorPlayer.isOnline())
            return null;

        if (!superiorPlayer.hasPermission("superior.island.rankup")) {
            Message.NO_COMMAND_PERMISSION.send(superiorPlayer, "superior.island.rankup");
            return null;
        }

        if (!island.hasPermission(superiorPlayer, IslandPrivileges.RANKUP)) {
            Message.NO_RANKUP_PERMISSION.send(superiorPlayer, island.getRequiredPlayerRole(IslandPrivileges.RANKUP));
            return null;
        }

        UpgradeOffer offer = getOffer(island, id);
        if (offer == null)
            return null;

        if (getWork(island, offer.getId()) != null) {
            Message.UPGRADE_WORKS_ALREADY_STARTED.send(superiorPlayer, getDisplayName(offer.getId()));
            return null;
        }

        if (offer.getNextLevel() == null) {
            Message.MAXIMUM_LEVEL.send(superiorPlayer, offer.getCurrentLevel());
            return null;
        }

        for (Map.Entry<String, String> permission : offer.getPermissions().entrySet()) {
            if (!superiorPlayer.hasPermission(permission.getKey())) {
                Message.UPGRADE_REQUIREMENT_MISSING.send(superiorPlayer, permission.getValue());
                return null;
            }
        }

        if (offer.getUpgrade() != null && island.hasActiveUpgradeCooldown()) {
            long timeLeft = island.getLastTimeUpgrade() + plugin.getSettings().getUpgradeCooldown() - System.currentTimeMillis();
            Message.UPGRADE_COOLDOWN_FORMAT.send(superiorPlayer, Formatters.TIME_FORMATTER.format(
                    Duration.ofMillis(timeLeft), superiorPlayer.getUserLocale()));
            return null;
        }

        String failedCheck = offer.getFailedCheck(superiorPlayer);
        if (!failedCheck.isEmpty()) {
            Message.CUSTOM.send(superiorPlayer, failedCheck, false);
            return null;
        }

        int maxWorks = getMaxWorks(superiorPlayer);
        if (offer.getRequirements().getDuration() > 0 && getWorks(island).size() >= maxWorks) {
            Message.UPGRADE_WORKS_LIMIT.send(superiorPlayer, maxWorks);
            return null;
        }

        return offer;
    }

    private static boolean checkCosts(SuperiorPlayer superiorPlayer, List<UpgradeCost> costs, List<ItemCost> items) {
        Player player = superiorPlayer.asPlayer();

        if (!IslandUtils.hasEnoughBalance(costs, superiorPlayer)) {
            Message.NOT_ENOUGH_MONEY_TO_UPGRADE.send(superiorPlayer);
            return false;
        }

        for (ItemCost item : items) {
            if (item.count(player.getInventory()) < item.getAmount()) {
                sendMissingItem(superiorPlayer, player, item);
                return false;
            }
        }

        return true;
    }

    private static void sendMissingItem(SuperiorPlayer superiorPlayer, Player player, ItemCost item) {
        Message.UPGRADE_ITEMS_MISSING.send(superiorPlayer, item.getDisplayName(), item.count(player.getInventory()), item.getAmount());
    }

    /**
     * @return The reason why the player couldn't pay, or null if everything was paid.
     */
    @Nullable
    private static String pay(Island island, SuperiorPlayer superiorPlayer, List<UpgradeCost> costs) {
        BigDecimal paidMoney = BigDecimal.ZERO;

        for (UpgradeCost cost : costs) {
            if (cost instanceof BankUpgradeCost) {
                // There is never another cost with this one.
                return ((SIslandBank) island.getIslandBank()).chargeUpgrade(superiorPlayer, cost.getCost());
            } else if (!(cost instanceof VaultUpgradeCost)) {
                cost.withdrawCost(superiorPlayer);
            } else if (cost.getCost().signum() > 0) {
                EconomyProvider.EconomyResult result = plugin.getProviders().withdrawMoney(superiorPlayer, cost.getCost());
                if (result.hasFailed()) {
                    if (paidMoney.signum() > 0)
                        plugin.getProviders().depositMoney(superiorPlayer, paidMoney);
                    return result.getErrorMessage();
                }
                paidMoney = paidMoney.add(cost.getCost());
            }
        }

        return null;
    }

    /* END */

    private void complete(Island island, UpgradeWork work) {
        // Removed first, so an error can never give the upgrade again every second.
        removeWork(island, work);
        apply(island, work);
    }

    private void apply(Island island, UpgradeWork work) {
        boolean applied;
        try {
            applied = work.getUpgrade().equals(BANK_ID) ? applyBankTier(island, work) : applyUpgrade(island, work);
        } catch (Throwable error) {
            Log.error(error, "Couldn't give the level ", work.getLevel(), " of ", work.getUpgrade(), " to the island ",
                    island.getUniqueId(), ":");
            return;
        }

        plugin.getMenus().refreshUpgrades(island);

        if (applied) {
            for (SuperiorPlayer islandMember : island.getIslandMembers(true)) {
                islandMember.runIfOnline(player -> GameSoundImpl.playSound(player,
                        BuiltinModules.UPGRADES.getConfiguration().getCompletionSound()));
            }
        }
    }

    private static boolean applyBankTier(Island island, UpgradeWork work) {
        BankModule.Configuration configuration = BuiltinModules.BANK.getConfiguration();
        List<String> tiers = new ArrayList<>(configuration.getTierIds());
        String currentTier = island.getIslandBank().getTier();
        String newTier = work.getLevel();

        if (!tiers.contains(newTier)) {
            // The tier was renamed or removed during the works.
            BankTier nextTier = configuration.getNextTier(currentTier);
            if (nextTier == null) {
                Log.warn("The bank tier ", newTier, " that was paid by ", work.getPayerName(), " doesn't exist anymore.");
                return false;
            }
            newTier = nextTier.getId();
        } else if (tiers.indexOf(currentTier) >= tiers.indexOf(newTier)) {
            // An admin already gave this tier.
            return false;
        }

        ((SIslandBank) island.getIslandBank()).completeUpgrade(work.getPayer(), work.getPayerName(), newTier, work.getMoney());
        return true;
    }

    private boolean applyUpgrade(Island island, UpgradeWork work) {
        Upgrade upgrade = plugin.getUpgrades().getUpgrade(work.getUpgrade());
        if (upgrade == null) {
            Log.warn("The upgrade ", work.getUpgrade(), " that was paid by ", work.getPayerName(), " doesn't exist anymore.");
            return false;
        }

        // An admin already gave this level.
        if (island.getUpgradeLevel(upgrade).getLevel() >= Integer.parseInt(work.getLevel()))
            return false;

        // The commands use the island of the player: if they left, it must not be their new island.
        SuperiorPlayer payer = plugin.getPlayers().getSuperiorPlayer(work.getPayer());
        SuperiorPlayer commandsPlayer = island.isMember(payer) ? payer : island.getOwner();
        boolean hasMessage = false;

        for (String command : work.getCommands()) {
            hasMessage |= command.contains(" msgall ");
            String parsedCommand = placeholdersService.get().parsePlaceholders(commandsPlayer.asOfflinePlayer(), command
                    .replace("%player%", commandsPlayer.getName())
                    .replace("%leader%", island.getOwner().getName()));
            try {
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), parsedCommand);
            } catch (Throwable error) {
                Log.error(error, "An unexpected error occurred while executing command:\n", parsedCommand);
            }
        }

        if (!hasMessage)
            IslandUtils.sendMessage(island, Message.UPGRADE_WORKS_COMPLETED, Collections.emptyList(),
                    getDisplayName(work.getUpgrade()), work.getLevel());

        return true;
    }

    /* ADMINS */

    /**
     * @return Whether there were works to cancel.
     */
    public boolean cancel(Island island, String id, boolean refund) {
        UpgradeWork work = getWork(island, id);
        if (work == null)
            return false;

        removeWork(island, work);
        IslandUtils.sendMessage(island, refund ? Message.UPGRADE_WORKS_CANCELLED_REFUND : Message.UPGRADE_WORKS_CANCELLED,
                Collections.emptyList(), getDisplayName(work.getUpgrade()), work.getPayerName());

        if (refund)
            refund(work);

        return true;
    }

    /**
     * @return Whether there were works to speed up.
     */
    public boolean speedUp(Island island, String id, long time) {
        UpgradeWork work = getWork(island, id);
        if (work == null)
            return false;

        if (work.getTimeLeft() <= time) {
            complete(island, work);
            return true;
        }

        List<UpgradeWork> islandWorks = new ArrayList<>(getWorks(island));
        islandWorks.set(islandWorks.indexOf(work), work.withEndTime(work.getEndTime() - time));
        setWorks(island, islandWorks);
        return true;
    }

    private void refund(UpgradeWork work) {
        SuperiorPlayer payer = plugin.getPlayers().getSuperiorPlayer(work.getPayer());

        if (work.getMoney().signum() > 0) {
            String failure;
            try {
                // The money must return to the economy it came from.
                EconomyProvider.EconomyResult result = work.getUpgrade().equals(BANK_ID) ?
                        plugin.getProviders().depositMoneyForBanks(payer, work.getMoney()) :
                        plugin.getProviders().depositMoney(payer, work.getMoney());
                failure = result.hasFailed() ? result.getErrorMessage() : null;
            } catch (Throwable error) {
                failure = error.toString();
            }
            if (failure != null)
                Log.error("Couldn't refund ", work.getMoney(), " to ", work.getPayerName(), " for ", work.getUpgrade(), ": ", failure);
        }

        giveItems(payer, work.getItems());
    }

    /* ITEMS */

    /**
     * Gives items to a player. The ones they can't receive now are kept until they can.
     */
    private static void giveItems(SuperiorPlayer superiorPlayer, List<ItemCost> items) {
        if (items.isEmpty())
            return;

        Player player = superiorPlayer.asPlayer();
        List<ItemCost> leftovers = player == null || !player.isOnline() || player.isDead() ? items :
                ItemCost.give(player.getInventory(), items);
        if (leftovers.isEmpty())
            return;

        List<ItemCost> keptItems = new ArrayList<>();
        byte[] data = getData(superiorPlayer, KEPT_ITEMS_KEY);
        if (data != null) {
            try {
                keptItems.addAll(UpgradeWork.deserializeItems(data));
            } catch (Exception error) {
                Log.error(error, "Couldn't load the items kept for ", superiorPlayer.getName(), ":");
            }
        }
        keptItems.addAll(leftovers);
        setData(superiorPlayer, KEPT_ITEMS_KEY, UpgradeWork.serializeItems(keptItems));

        Message.UPGRADE_ITEMS_KEPT.send(superiorPlayer);
    }

    private static void giveKeptItems(SuperiorPlayer superiorPlayer, Player player) {
        byte[] data = player.isDead() ? null : getData(superiorPlayer, KEPT_ITEMS_KEY);
        if (data == null)
            return;

        try {
            List<ItemCost> keptItems = UpgradeWork.deserializeItems(data);
            List<ItemCost> leftovers = ItemCost.give(player.getInventory(), keptItems);
            if (leftovers.stream().mapToInt(ItemCost::getAmount).sum() == keptItems.stream().mapToInt(ItemCost::getAmount).sum())
                return;

            setData(superiorPlayer, KEPT_ITEMS_KEY, leftovers.isEmpty() ? null : UpgradeWork.serializeItems(leftovers));
            Message.UPGRADE_ITEMS_RETURNED.send(superiorPlayer);
        } catch (Exception error) {
            Log.error(error, "Couldn't give the items kept for ", superiorPlayer.getName(), ":");
        }
    }

    /* DATA */

    private void removeWork(Island island, UpgradeWork work) {
        List<UpgradeWork> islandWorks = new ArrayList<>(getWorks(island));
        islandWorks.remove(work);
        setWorks(island, islandWorks);
    }

    private void setWorks(Island island, List<UpgradeWork> islandWorks) {
        if (islandWorks.isEmpty()) {
            this.works.remove(island.getUniqueId());
            setData(island, WORKS_KEY, null);
        } else {
            this.works.put(island.getUniqueId(), Collections.unmodifiableList(islandWorks));
            setData(island, WORKS_KEY, UpgradeWork.serialize(islandWorks));
        }

        plugin.getMenus().refreshUpgrades(island);
    }

    @Nullable
    private static byte[] getData(IPersistentDataHolder holder, String key) {
        return holder.isPersistentDataContainerEmpty() ? null :
                holder.getPersistentDataContainer().get(key, PersistentDataType.BYTE_ARRAY);
    }

    private static void setData(IPersistentDataHolder holder, String key, @Nullable byte[] data) {
        if (data == null) {
            holder.getPersistentDataContainer().remove(key);
        } else {
            holder.getPersistentDataContainer().put(key, PersistentDataType.BYTE_ARRAY, data);
        }
        holder.savePersistentDataContainer();
    }

}
