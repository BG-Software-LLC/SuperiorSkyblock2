package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.EnumHelper;
import com.bgsoftware.superiorskyblock.core.collections.view.CharIterator;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import com.bgsoftware.superiorskyblock.core.menu.AbstractMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.BankActionButton;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.BankBackButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import com.bgsoftware.superiorskyblock.core.menu.view.impl.IslandMenuView;
import org.bukkit.configuration.ConfigurationSection;

import java.util.List;
import java.util.Locale;

/**
 * The main menu of the bank, and the menus for depositing and withdrawing money.
 */
public class MenuIslandBank extends AbstractMenu<IslandMenuView, IslandViewArgs> {

    private MenuIslandBank(String identifier, MenuParseResult<IslandMenuView> parseResult) {
        super(identifier, parseResult);
    }

    @Override
    protected IslandMenuView createViewInternal(SuperiorPlayer superiorPlayer, IslandViewArgs args,
                                                @Nullable MenuView<?, ?> previousMenuView) {
        return new IslandMenuView(superiorPlayer, previousMenuView, this, args);
    }

    public void refreshViews(Island island) {
        refreshViews(view -> view.getIsland().equals(island));
    }

    @Nullable
    public static MenuIslandBank createInstance() {
        MenuParserImpl.getInstance().replacePatternMenu("island-bank.yml");
        return createInstance(MenuIdentifiers.MENU_ISLAND_BANK, "island-bank.yml");
    }

    @Nullable
    public static MenuIslandBank createDepositInstance() {
        return createInstance(MenuIdentifiers.MENU_BANK_DEPOSIT, "bank-deposit.yml");
    }

    @Nullable
    public static MenuIslandBank createWithdrawInstance() {
        return createInstance(MenuIdentifiers.MENU_BANK_WITHDRAW, "bank-withdraw.yml");
    }

    @Nullable
    private static MenuIslandBank createInstance(String identifier, String fileName) {
        MenuParseResult<IslandMenuView> menuParseResult = MenuParserImpl.getInstance().loadMenu(fileName, null);

        if (menuParseResult == null)
            return null;

        CharIterator itemChars = menuParseResult.getPatternSlots().getChars();
        while (itemChars.hasNext()) {
            char itemChar = itemChars.next();

            ConfigurationSection itemSection = menuParseResult.getConfig().getConfigurationSection("items." + itemChar);
            if (itemSection == null)
                continue;

            List<Integer> slots = menuParseResult.getSlotsForChar(itemChar);
            String actionName = itemSection.getString("action", "NONE").toUpperCase(Locale.ENGLISH);

            if (actionName.equals("BACK")) {
                menuParseResult.getLayoutBuilder().mapButtons(slots, new BankBackButton.Builder<>());
                continue;
            }

            BankActionButton.Action action = EnumHelper.getEnum(BankActionButton.Action.class, actionName);
            if (action == null) {
                Log.warnFromFile(fileName, "Invalid action '", actionName, "' at ", itemSection.getCurrentPath(), ", skipping...");
                action = BankActionButton.Action.NONE;
            }

            menuParseResult.getLayoutBuilder().mapButtons(slots, new BankActionButton.Builder("menus/" + fileName, action, itemSection));
        }

        return new MenuIslandBank(identifier, menuParseResult);
    }

}
