package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.island.bank.BankTransaction;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.PagedMenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractPagedMenuButton;
import com.bgsoftware.superiorskyblock.core.menu.button.PagedMenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuBankLogs;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.player.PlayerNames;
import org.bukkit.inventory.ItemStack;

public class BankLogsPagedObjectButton extends AbstractPagedMenuButton<MenuBankLogs.View, BankTransaction> {

    private BankLogsPagedObjectButton(MenuTemplateButton<MenuBankLogs.View> templateButton, MenuBankLogs.View menuView) {
        super(templateButton, menuView);
    }

    @Override
    public ItemStack modifyViewItem(ItemBuilder ignored) {
        TemplateItem templateItem = menuView.getTransactionItem(pagedObject.getAction());
        if (templateItem == null)
            return null;

        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        return templateItem.getBuilder()
                .replaceAll("{id}", pagedObject.getPosition() + "")
                .replaceAll("{player}", pagedObject.getPlayer() == null ? "Console" :
                        PlayerNames.display(plugin.getPlayers().getSuperiorPlayer(pagedObject.getPlayer())))
                .replaceAll("{amount}", Formatters.NUMBER_FORMATTER.format(pagedObject.getAmount()))
                .replaceAll("{time}", BankActionButton.formatTimeSince(pagedObject.getTime(), inventoryViewer.getUserLocale()))
                .replaceAll("{date}", pagedObject.getDate())
                // Only used by upgrades.
                .replaceAll("{tier}", BuiltinModules.BANK.getConfiguration().getTierByCost(pagedObject.getAmount()))
                .asSkullOf(inventoryViewer)
                .build(inventoryViewer);
    }

    public static class Builder extends PagedMenuTemplateButtonImpl.AbstractBuilder<MenuBankLogs.View, BankTransaction> {

        @Override
        public PagedMenuTemplateButton<MenuBankLogs.View, BankTransaction> build() {
            return new PagedMenuTemplateButtonImpl<>(this, BankLogsPagedObjectButton.class,
                    BankLogsPagedObjectButton::new);
        }

    }

}
