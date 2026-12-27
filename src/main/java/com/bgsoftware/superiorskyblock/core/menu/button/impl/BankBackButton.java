package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.view.AbstractMenuView;
import com.bgsoftware.superiorskyblock.core.menu.view.IIslandMenuView;

/**
 * Goes back to the previous menu, or to the island bank if there is none (/is bank logs).
 */
public class BankBackButton<V extends AbstractMenuView<V, ?>> extends AbstractMenuViewButton<V> {

    private BankBackButton(AbstractMenuTemplateButton<V> templateButton, V menuView) {
        super(templateButton, menuView);
    }

    @Override
    public void onButtonClick(ButtonClickContext<V> context) {
        if (menuView.getPreviousMenuView() != null && menuView.getMenu().isPreviousMoveAllowed()) {
            // Closing the menu opens the previous one.
            menuView.setPreviousMove(true);
            menuView.setClickedCloseButton();
            context.getPlayer().closeInventory();
        } else {
            menuView.setPreviousMove(false);
            plugin.getMenus().openIslandBank(menuView.getInventoryViewer(), null, ((IIslandMenuView) menuView).getIsland());
        }
    }

    public static class Builder<V extends AbstractMenuView<V, ?>> extends AbstractMenuTemplateButton.AbstractBuilder<V> {

        @Override
        public MenuTemplateButton<V> build() {
            return new MenuTemplateButtonImpl<>(this, BankBackButton.class, BankBackButton::new);
        }

    }

}
