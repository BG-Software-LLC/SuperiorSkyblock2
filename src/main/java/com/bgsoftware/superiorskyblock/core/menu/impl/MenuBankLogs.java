package com.bgsoftware.superiorskyblock.core.menu.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.enums.BankAction;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.bank.BankTransaction;
import com.bgsoftware.superiorskyblock.api.menu.Menu;
import com.bgsoftware.superiorskyblock.api.menu.layout.PagedMenuLayout;
import com.bgsoftware.superiorskyblock.api.menu.view.MenuView;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.menu.AbstractPagedMenu;
import com.bgsoftware.superiorskyblock.core.menu.MenuIdentifiers;
import com.bgsoftware.superiorskyblock.core.menu.MenuParseResult;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.BankActionButton;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.BankBackButton;
import com.bgsoftware.superiorskyblock.core.menu.button.impl.BankLogsPagedObjectButton;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserImpl;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserUtils;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractPagedMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IIslandMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class MenuBankLogs extends AbstractPagedMenu<MenuBankLogs.View, IslandViewArgs, BankTransaction> {

    private final Map<BankAction, TemplateItem> transactionItems;

    private MenuBankLogs(MenuParseResult<View> parseResult, Map<BankAction, TemplateItem> transactionItems) {
        super(MenuIdentifiers.MENU_BANK_LOGS, parseResult, false);
        this.transactionItems = transactionItems;
    }

    @Override
    protected View createViewInternal(SuperiorPlayer superiorPlayer, IslandViewArgs args,
                                      @Nullable MenuView<?, ?> previousMenuView) {
        return new View(superiorPlayer, previousMenuView, this, args);
    }

    public void refreshViews(Island island) {
        this.refreshViews(view -> view.island.equals(island));
    }

    @Nullable
    public static MenuBankLogs createInstance() {
        MenuParserImpl.getInstance().replacePatternMenu("bank-logs.yml");

        MenuParseResult<View> menuParseResult = MenuParserImpl.getInstance().loadMenu("bank-logs.yml",
                null, new BankLogsPagedObjectButton.Builder());

        if (menuParseResult == null)
            return null;

        YamlConfiguration cfg = menuParseResult.getConfig();

        menuParseResult.getLayoutBuilder().mapButtons(MenuParserImpl.getInstance().parseButtonSlots(cfg, "back",
                menuParseResult.getPatternSlots()), new BankBackButton.Builder<>());

        Map<BankAction, TemplateItem> transactionItems = new EnumMap<>(BankAction.class);
        ConfigurationSection logsSection = cfg.getConfigurationSection("items." + cfg.getString("slots"));
        if (logsSection != null) {
            loadTransactionItem(transactionItems, BankAction.DEPOSIT_COMPLETED, logsSection, "deposit");
            loadTransactionItem(transactionItems, BankAction.WITHDRAW_COMPLETED, logsSection, "withdraw");
            loadTransactionItem(transactionItems, BankAction.INTEREST_COMPLETED, logsSection, "interest");
            loadTransactionItem(transactionItems, BankAction.UPGRADE_COMPLETED, logsSection, "upgrade");
        }

        return new MenuBankLogs(menuParseResult, transactionItems);
    }

    private static void loadTransactionItem(Map<BankAction, TemplateItem> transactionItems, BankAction bankAction,
                                            ConfigurationSection logsSection, String key) {
        TemplateItem templateItem = MenuParserUtils.getItemStack("menus/bank-logs.yml", logsSection.getConfigurationSection(key));
        if (templateItem != null)
            transactionItems.put(bankAction, templateItem);
    }

    public static class View extends AbstractPagedMenuView<View, IslandViewArgs, BankTransaction> implements IIslandMenuView {

        private final Island island;

        View(SuperiorPlayer inventoryViewer, @Nullable MenuView<?, ?> previousMenuView,
             Menu<View, IslandViewArgs> menu, IslandViewArgs args) {
            super(inventoryViewer, previousMenuView, menu);
            this.island = args.getIsland();
        }

        @Override
        public Island getIsland() {
            return this.island;
        }

        @Nullable
        public TemplateItem getTransactionItem(BankAction bankAction) {
            return ((MenuBankLogs) (Menu<?, ?>) getMenu()).transactionItems.get(bankAction);
        }

        // Called when the menu is built, which is not on the main thread: the logs may be loaded from the database.
        @Override
        public Object[] getTitleArgs() {
            int transactionsPerPage = Math.max(1, ((PagedMenuLayout<View>) getMenu().getLayout()).getObjectsPerPageCount());
            int pages = Math.max(1, (getPagedObjects().size() + transactionsPerPage - 1) / transactionsPerPage);
            return new Object[]{getCurrentPage(), pages};
        }

        @Override
        protected List<BankTransaction> requestObjects() {
            // Refused transactions are only for admins, using /is admin banklogs.
            return this.island.getIslandBank().getAllTransactions().stream()
                    .filter(transaction -> getTransactionItem(transaction.getAction()) != null)
                    .sorted(BankActionButton.NEWEST_FIRST)
                    .collect(Collectors.toList());
        }

    }

}
