package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.Menu;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.upgrades.Upgrade;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.collections.view.CharIterator;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.menu.AbstractMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.BankBackButton;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.UpgradeButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import com.bgsoftware.superiorskyblock.core.menu.view.impl.IslandMenuView;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWorks;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.Inventory;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MenuIslandUpgrades extends AbstractMenu<IslandMenuView, IslandViewArgs> {

    private MenuIslandUpgrades(MenuParseResult<IslandMenuView> parseResult) {
        super(MenuIdentifiers.MENU_ISLAND_UPGRADES, parseResult);
    }

    @Override
    protected IslandMenuView createViewInternal(SuperiorPlayer superiorPlayer, IslandViewArgs args,
                                                @Nullable MenuView<?, ?> previousMenuView) {
        return new View(superiorPlayer, previousMenuView, this, args);
    }

    public void refreshViews(Island island) {
        refreshViews(view -> view.getIsland().equals(island));
    }

    /**
     * Update the time of the works in the opened menus, without opening them again.
     */
    public void updateWorks() {
        filterViews(view -> view.hasInventory() && !view.isRefreshing() &&
                !BuiltinModules.UPGRADES.getWorks().getWorks(view.getIsland()).isEmpty(), view -> {
            Inventory inventory = view.getInventory();
            for (int slot = 0; slot < inventory.getSize(); ++slot) {
                MenuTemplateButton<IslandMenuView> button = getLayout().getButton(slot);
                if (button instanceof UpgradeButton.Template && ((UpgradeButton.Template) button).hasWorks(view.getIsland()))
                    inventory.setItem(slot, button.createViewButton(view).createViewItem());
            }
        });
    }

    @Nullable
    public static MenuIslandUpgrades createInstance() {
        MenuParserImpl.getInstance().replacePatternMenu("upgrades.yml");
        MenuParseResult<IslandMenuView> menuParseResult = MenuParserImpl.getInstance().loadMenu("upgrades.yml", null);

        if (menuParseResult == null)
            return null;

        Map<String, String> displayNames = new HashMap<>();

        CharIterator itemChars = menuParseResult.getPatternSlots().getChars();
        while (itemChars.hasNext()) {
            char itemChar = itemChars.next();

            ConfigurationSection itemSection = menuParseResult.getConfig().getConfigurationSection("items." + itemChar);
            if (itemSection == null)
                continue;

            List<Integer> slots = menuParseResult.getSlotsForChar(itemChar);
            String upgradeName = itemSection.getString("upgrade");
            String actionName = itemSection.getString("action", "NONE").toUpperCase(Locale.ENGLISH);

            if (upgradeName != null) {
                boolean isBank = upgradeName.equalsIgnoreCase(UpgradeWorks.BANK_ID);
                Upgrade upgrade = isBank ? null : plugin.getUpgrades().getUpgrade(upgradeName);

                if (upgrade == null && !isBank) {
                    Log.warnFromFile("upgrades.yml", "There is no upgrade with the name '", upgradeName, "', skipping...");
                    continue;
                }

                String id = isBank ? UpgradeWorks.BANK_ID : upgrade.getName();
                if (upgrade != null)
                    upgrade.setSlots(slots);

                displayNames.put(id, Formatters.STRIP_COLOR_FORMATTER.format(
                        Formatters.COLOR_FORMATTER.format(itemSection.getString("name", id))));
                menuParseResult.getLayoutBuilder().mapButtons(slots, new UpgradeButton.Builder(id, itemSection));
            } else if (actionName.equals("BACK")) {
                menuParseResult.getLayoutBuilder().mapButtons(slots, new BankBackButton.Builder<>());
            } else if (actionName.equals("CLOSE") || actionName.equals("WORKS")) {
                menuParseResult.getLayoutBuilder().mapButtons(slots, new UpgradeButton.Builder(actionName, itemSection));
            } else if (!actionName.equals("NONE")) {
                Log.warnFromFile("upgrades.yml", "Invalid action '", actionName, "' at ", itemSection.getCurrentPath(), ", skipping...");
            }
        }

        BuiltinModules.UPGRADES.getWorks().setDisplayNames(displayNames);

        return new MenuIslandUpgrades(menuParseResult);
    }

    public static class View extends IslandMenuView {

        // Double clicks must not confirm.
        private static final long CONFIRM_DELAY = 500L;

        // The permissions cannot be read from other threads, where the items are created.
        private final int maxWorks;
        @Nullable
        private volatile String offerToConfirm;
        private long confirmTime;

        View(SuperiorPlayer inventoryViewer, @Nullable MenuView<?, ?> previousMenuView,
             Menu<IslandMenuView, IslandViewArgs> menu, IslandViewArgs args) {
            super(inventoryViewer, previousMenuView, menu, args);
            this.maxWorks = BuiltinModules.UPGRADES.getWorks().getMaxWorks(inventoryViewer);
        }

        public int getMaxWorks() {
            return this.maxWorks;
        }

        public void askConfirmation(@Nullable String offerKey) {
            this.offerToConfirm = offerKey;
            this.confirmTime = System.currentTimeMillis();
        }

        public boolean isWaitingForConfirmation(String offerKey) {
            return offerKey.equals(this.offerToConfirm);
        }

        public boolean canConfirm() {
            return System.currentTimeMillis() - this.confirmTime >= CONFIRM_DELAY;
        }

    }

}
