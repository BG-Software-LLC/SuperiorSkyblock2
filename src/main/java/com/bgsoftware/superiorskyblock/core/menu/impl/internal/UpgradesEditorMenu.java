package com.bgsoftware.superiorskyblock.core.menu.impl.internal;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.common.config.CommentedConfiguration;
import com.bgsoftware.superiorskyblock.SuperiorSkyblockPlugin;
import com.bgsoftware.superiorskyblock.api.upgrades.Upgrade;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.EnumHelper;
import com.bgsoftware.superiorskyblock.core.Materials;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.BankActionButton;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.core.threads.BukkitExecutor;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.upgrades.commands.CmdAdminUpgradesEditor;
import com.bgsoftware.superiorskyblock.module.upgrades.works.ItemCost;
import com.bgsoftware.superiorskyblock.module.upgrades.works.LevelConfigWriter;
import com.bgsoftware.superiorskyblock.module.upgrades.works.LevelRequirements;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWorks;
import com.bgsoftware.superiorskyblock.player.SignInput;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The menus where admins edit the price, the items, the permissions and the duration of the upgrades.
 * They write in the config files of the modules, and the changes are used immediately.
 */
public class UpgradesEditorMenu implements InventoryHolder {

    private static final SuperiorSkyblockPlugin plugin = SuperiorSkyblockPlugin.getPlugin();

    private static final int PRICE_SLOT = 11;
    private static final int DURATION_SLOT = 13;
    private static final int PERMISSIONS_SLOT = 15;
    private static final int BACK_SLOT = 49;
    private static final int[] ITEM_SLOTS = {28, 29, 30, 31, 32, 33, 34, 37, 38, 39, 40, 41, 42, 43};

    private final Player player;
    private final SuperiorPlayer superiorPlayer;
    // Null in the list of the upgrades.
    @Nullable
    private final String upgrade;
    // Null in the list of the levels.
    @Nullable
    private final String level;
    // The upgrades or levels to open.
    private final Map<Integer, String> targets = new HashMap<>();
    private final Inventory inventory;

    private UpgradesEditorMenu(Player player, @Nullable String upgrade, @Nullable String level) {
        this.player = player;
        this.superiorPlayer = plugin.getPlayers().getSuperiorPlayer(player);
        this.upgrade = upgrade;
        this.level = level;
        String name = upgrade == null ? "" : BuiltinModules.UPGRADES.getWorks().getDisplayName(upgrade);
        this.inventory = plugin.getProviders().getUIProvider().createInventory(this, 54,
                getLines(Message.UPGRADES_EDITOR_TITLE, name, level == null ? "" : level).get(0));
    }

    public static void openUpgrades(Player player) {
        new UpgradesEditorMenu(player, null, null).open();
    }

    private void open() {
        refresh();
        this.player.openInventory(this.inventory);
    }

    // Inventories cannot be opened while a click is handled.
    private void openLater(@Nullable String upgrade, @Nullable String level) {
        BukkitExecutor.sync(() -> {
            if (this.player.isOnline())
                new UpgradesEditorMenu(this.player, upgrade, level).open();
        }, 1L);
    }

    @Override
    public Inventory getInventory() {
        return this.inventory;
    }

    /* CLICKS */

    public void onClick(InventoryClickEvent event) {
        // The permission may have been removed while the menu was opened.
        if (!this.player.hasPermission(CmdAdminUpgradesEditor.PERMISSION)) {
            BukkitExecutor.sync(this.player::closeInventory, 1L);
            return;
        }

        if (!this.inventory.equals(event.getClickedInventory())) {
            ItemStack clickedItem = event.getCurrentItem();
            if (this.level != null && clickedItem != null && clickedItem.getType() != Material.AIR)
                addItem(clickedItem);
            return;
        }

        int slot = event.getSlot();

        if (slot == BACK_SLOT) {
            if (this.upgrade == null) {
                BukkitExecutor.sync(this.player::closeInventory, 1L);
            } else {
                openLater(this.level == null ? null : this.upgrade, null);
            }
        } else if (this.level == null) {
            String target = this.targets.get(slot);
            if (target != null)
                openLater(this.upgrade == null ? target : this.upgrade, this.upgrade == null ? null : target);
        } else if (slot == PRICE_SLOT) {
            askPrice();
        } else if (slot == DURATION_SLOT) {
            askText(false, Message.UPGRADES_EDITOR_ASK_DURATION, text -> {
                if (LevelRequirements.parseDuration(text) < 0) {
                    Message.INVALID_DURATION.send(this.superiorPlayer, text);
                } else {
                    edit(section -> section.set("duration", text));
                }
            });
        } else if (slot == PERMISSIONS_SLOT) {
            if (isDropClick(event.getClick())) {
                edit(section -> {
                    List<Object> permissions = new ArrayList<>(getList(section, "required-permissions"));
                    if (!permissions.isEmpty())
                        permissions.remove(permissions.size() - 1);
                    section.set("required-permissions", permissions);
                });
            } else {
                askPermission();
            }
        } else {
            for (int i = 0; i < ITEM_SLOTS.length; ++i) {
                if (ITEM_SLOTS[i] == slot)
                    changeItem(i, event.getClick());
            }
        }
    }

    private static boolean isDropClick(ClickType clickType) {
        return clickType == ClickType.DROP || clickType == ClickType.CONTROL_DROP;
    }

    private void askPrice() {
        ConfigurationSection section = getLevelSection(loadConfig());
        if (section == null || !isPriceEditable(section))
            return;

        askText(false, Message.UPGRADES_EDITOR_ASK_PRICE, text -> {
            BigDecimal price = BankActionButton.parseAmount(text);
            if (price == null) {
                Message.INVALID_AMOUNT.send(this.superiorPlayer, text);
            } else {
                edit(newSection -> newSection.set(getPriceKey(), toConfigNumber(price)));
            }
        });
    }

    private void askPermission() {
        // Permissions are too long for signs. The first word is the permission, the others are its text.
        askText(true, Message.UPGRADES_EDITOR_ASK_PERMISSION, text -> {
            String[] words = text.trim().split("\\s+", 2);
            Map<String, Object> permission = new LinkedHashMap<>();
            permission.put("permission", words[0]);
            permission.put("text", words.length == 1 ? words[0] : words[1]);
            edit(section -> {
                List<Object> permissions = new ArrayList<>(getList(section, "required-permissions"));
                permissions.add(permission);
                section.set("required-permissions", permissions);
            });
        });
    }

    private void askText(boolean useChat, Message message, Consumer<String> onText) {
        Consumer<String> onInput = text -> {
            if (!this.player.isOnline())
                return;
            // Nothing was written: the admin changed their mind.
            if (!text.trim().isEmpty() && !text.trim().equals("-"))
                onText.accept(text.trim());
            new UpgradesEditorMenu(this.player, this.upgrade, this.level).open();
        };

        Runnable chatRequest = () -> message.send(this.superiorPlayer);

        BukkitExecutor.sync(() -> {
            this.player.closeInventory();
            if (useChat) {
                SignInput.useChat(this.player, chatRequest, onInput);
            } else {
                SignInput.openOrUseChat(this.player, getLines(Message.UPGRADES_EDITOR_SIGN), chatRequest, onInput);
            }
        }, 1L);
    }

    private void addItem(ItemStack itemStack) {
        ItemCost newItem = new ItemCost(itemStack, itemStack.getAmount(), null);
        if (!newItem.canBeSaved()) {
            Message.UPGRADES_EDITOR_FAILED.send(this.superiorPlayer);
            return;
        }

        edit(section -> {
            List<Object> items = new ArrayList<>(getList(section, "items"));

            for (int i = 0; i < items.size(); ++i) {
                ItemCost item = ItemCost.fromConfig((Map<?, ?>) items.get(i));
                if (item != null && item.isSimilar(itemStack)) {
                    items.set(i, item.withAmount(limitAmount(item, item.getAmount() + itemStack.getAmount())).toConfig());
                    section.set("items", items);
                    return;
                }
            }

            if (items.size() < ITEM_SLOTS.length)
                items.add(newItem.toConfig());
            section.set("items", items);
        });
    }

    private void changeItem(int index, ClickType clickType) {
        edit(section -> {
            List<Object> items = new ArrayList<>(getList(section, "items"));
            ItemCost item = index >= items.size() ? null : ItemCost.fromConfig((Map<?, ?>) items.get(index));
            if (item == null)
                return;

            if (isDropClick(clickType)) {
                items.remove(index);
            } else {
                int change = (clickType.isShiftClick() ? 16 : 1) * (clickType.isRightClick() ? -1 : 1);
                items.set(index, item.withAmount(limitAmount(item, item.getAmount() + change)).toConfig());
            }

            section.set("items", items);
        });
    }

    // Players can never have more than what fits in their inventory.
    private static int limitAmount(ItemCost item, int amount) {
        return Math.max(1, Math.min(36 * Math.max(1, item.getItem().getMaxStackSize()), amount));
    }

    /* CONFIG */

    private boolean isBank() {
        return UpgradeWorks.BANK_ID.equals(this.upgrade);
    }

    private File getConfigFile() {
        return new File(plugin.getDataFolder(), "modules/" + (isBank() ? "bank" : "upgrades") + "/config.yml");
    }

    private String getPriceKey() {
        return isBank() ? "upgrade-cost" : "price";
    }

    @Nullable
    private CommentedConfiguration loadConfig() {
        CommentedConfiguration config = CommentedConfiguration.loadConfiguration(getConfigFile());
        return config.hasFailed() ? null : config;
    }

    @Nullable
    private ConfigurationSection getLevelSection(@Nullable CommentedConfiguration config) {
        ConfigurationSection section = config == null ? null : config.getConfigurationSection(isBank() ? "tiers" : "upgrades");
        if (section != null && !isBank())
            section = section.getConfigurationSection(this.upgrade);
        return section == null ? null : section.getConfigurationSection(this.level);
    }

    private boolean isPriceEditable(ConfigurationSection section) {
        return isBank() || (!section.contains("prices") && section.getString("price-type", "money").equalsIgnoreCase("money"));
    }

    private static List<?> getList(ConfigurationSection section, String key) {
        List<?> list = section.getList(key);
        return list == null ? new ArrayList<>() : list;
    }

    private static Object toConfigNumber(BigDecimal number) {
        try {
            return number.longValueExact();
        } catch (ArithmeticException error) {
            return number.doubleValue();
        }
    }

    /**
     * The file is always read again before it is changed, so the changes made by hand are never lost.
     */
    private void edit(Consumer<ConfigurationSection> changes) {
        CommentedConfiguration config = loadConfig();
        ConfigurationSection section = getLevelSection(config);

        // If the file cannot be read, saving it would erase everything the admin wrote.
        if (section == null) {
            Message.UPGRADES_EDITOR_FAILED.send(this.superiorPlayer);
            return;
        }

        Map<String, Object> oldValues = section.getValues(false);
        changes.accept(section);
        List<String> changedKeys = new ArrayList<>();
        section.getValues(false).forEach((key, value) -> {
            if (!value.equals(oldValues.get(key)))
                changedKeys.add(key);
        });
        if (changedKeys.isEmpty())
            return;

        if (LevelRequirements.fromConfig(getConfigFile().getName(), section) == null) {
            Message.UPGRADES_EDITOR_FAILED.send(this.superiorPlayer);
            return;
        }

        try {
            LevelConfigWriter.save(getConfigFile(), config, section, changedKeys);
        } catch (Exception error) {
            Log.error(error, "Couldn't save the file ", getConfigFile(), ":");
            Message.UPGRADES_EDITOR_FAILED.send(this.superiorPlayer);
            return;
        }

        boolean updated = isBank() ? BuiltinModules.BANK.updateTier(this.level, section) :
                BuiltinModules.UPGRADES.updateLevel(this.upgrade, Integer.parseInt(this.level), section);
        if (!updated)
            Message.UPGRADES_EDITOR_FAILED.send(this.superiorPlayer);

        refresh();
    }

    /* ITEMS */

    private void refresh() {
        this.inventory.clear();
        this.targets.clear();

        if (this.upgrade == null) {
            fillUpgrades();
        } else if (this.level == null) {
            fillLevels();
        } else {
            fillLevel();
        }

        setItem(BACK_SLOT, Material.ARROW, 1, getLines(Message.UPGRADES_EDITOR_BACK));

        for (int slot = 0; slot < this.inventory.getSize(); ++slot) {
            if (this.inventory.getItem(slot) == null)
                setItem(slot, EnumHelper.getEnum(Material.class, "GREEN_STAINED_GLASS_PANE", "STAINED_GLASS_PANE"), 1, Collections.singletonList("&f "));
        }
    }

    private void fillUpgrades() {
        int slot = 10;
        if (BuiltinModules.BANK.isEnabled()) {
            this.targets.put(slot, UpgradeWorks.BANK_ID);
            slot = nextSlot(slot);
        }
        for (Upgrade upgrade : plugin.getUpgrades().getUpgrades()) {
            if (slot >= BACK_SLOT)
                break;
            this.targets.put(slot, upgrade.getName());
            slot = nextSlot(slot);
        }

        this.targets.forEach((targetSlot, id) -> setItem(targetSlot, id.equals(UpgradeWorks.BANK_ID) ? Material.GOLD_BLOCK : Material.PAPER, 1,
                getLines(Message.UPGRADES_EDITOR_UPGRADE, BuiltinModules.UPGRADES.getWorks().getDisplayName(id))));
    }

    private void fillLevels() {
        List<String> levels = new ArrayList<>();

        if (isBank()) {
            levels.addAll(BuiltinModules.BANK.getConfiguration().getTierIds());
            // Every bank has the first tier.
            if (!levels.isEmpty())
                levels.remove(0);
        } else {
            Upgrade upgrade = plugin.getUpgrades().getUpgrade(this.upgrade);
            // Nothing can be bought at the last level.
            for (int i = 1; upgrade != null && i < upgrade.getMaxUpgradeLevel(); ++i)
                levels.add(String.valueOf(i));
        }

        int slot = 10;
        for (String targetLevel : levels) {
            if (slot >= BACK_SLOT)
                break;
            this.targets.put(slot, targetLevel);
            setItem(slot, Material.PAPER, 1, isBank() ? getLines(Message.UPGRADES_EDITOR_TIER, targetLevel) :
                    getLines(Message.UPGRADES_EDITOR_LEVEL, targetLevel, Integer.parseInt(targetLevel) + 1));
            slot = nextSlot(slot);
        }
    }

    // Leaves the borders of the menu empty.
    private static int nextSlot(int slot) {
        return slot % 9 == 7 ? slot + 3 : slot + 1;
    }

    private void fillLevel() {
        ConfigurationSection section = getLevelSection(loadConfig());
        LevelRequirements requirements = section == null ? null : LevelRequirements.fromConfig(getConfigFile().getName(), section);
        if (requirements == null) {
            Message.UPGRADES_EDITOR_FAILED.send(this.superiorPlayer);
            return;
        }

        setItem(PRICE_SLOT, Material.GOLD_BLOCK, 1, isPriceEditable(section) ?
                getLines(Message.UPGRADES_EDITOR_PRICE, Formatters.NUMBER_FORMATTER.format(BigDecimal.valueOf(section.getDouble(getPriceKey())))) :
                getLines(Message.UPGRADES_EDITOR_PRICE_LOCKED));
        setItem(DURATION_SLOT, Materials.CLOCK.toBukkitType(), 1, getLines(Message.UPGRADES_EDITOR_DURATION, section.getString("duration", "0")));

        List<String> permissionLines = getLines(Message.UPGRADES_EDITOR_PERMISSIONS);
        requirements.getPermissions().forEach((permission, text) ->
                permissionLines.add("&7- &f" + text + " &8(" + permission + ")"));
        setItem(PERMISSIONS_SLOT, EnumHelper.getEnum(Material.class, "OAK_SIGN", "SIGN"), 1, permissionLines);

        List<ItemCost> items = requirements.getItems();
        for (int i = 0; i < ITEM_SLOTS.length && i < items.size(); ++i) {
            ItemCost item = items.get(i);
            ItemStack itemStack = item.getItem();
            itemStack.setAmount(Math.min(item.getAmount(), Math.max(1, itemStack.getMaxStackSize())));
            this.inventory.setItem(ITEM_SLOTS[i], new ItemBuilder(itemStack)
                    .appendLore(getLines(Message.UPGRADES_EDITOR_ITEM, item.getAmount())).build(this.superiorPlayer));
        }

        if (items.size() < ITEM_SLOTS.length)
            setItem(ITEM_SLOTS[items.size()], Material.HOPPER, 1, getLines(Message.UPGRADES_EDITOR_ADD_ITEM));
    }

    private void setItem(int slot, Material type, int amount, List<String> lines) {
        this.inventory.setItem(slot, new ItemBuilder(type).withAmount(amount).withName(lines.get(0))
                .withLore(lines.subList(1, lines.size())).build(this.superiorPlayer));
    }

    private List<String> getLines(Message message, Object... args) {
        Locale locale = this.superiorPlayer.getUserLocale();
        String text = message.getMessage(locale, args);
        return new ArrayList<>(Arrays.asList((text == null ? message.name() : text).split("\n")));
    }

}
