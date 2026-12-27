package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.upgrades.Upgrade;
import com.bgsoftware.superiorskyblock.api.world.GameSound;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.GameSoundImpl;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuIslandUpgrades;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserUtils;
import com.bgsoftware.superiorskyblock.core.menu.view.impl.IslandMenuView;
import com.bgsoftware.superiorskyblock.island.upgrade.SUpgradeLevel;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.upgrades.works.ItemCost;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeOffer;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWork;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWorks;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * The buttons of the upgrades menu: the upgrades, the bank, the list of the works and the close button.
 */
public class UpgradeButton extends AbstractMenuViewButton<IslandMenuView> {

    private UpgradeButton(AbstractMenuTemplateButton<IslandMenuView> templateButton, IslandMenuView menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template getTemplate() {
        return (Template) super.getTemplate();
    }

    /* CLICKS */

    @Override
    public void onButtonClick(ButtonClickContext<IslandMenuView> context) {
        String id = getTemplate().id;

        if (id.equals("CLOSE")) {
            menuView.forceCloseView();
            return;
        }

        if (id.equals("WORKS"))
            return;

        UpgradeWorks works = BuiltinModules.UPGRADES.getWorks();
        Island island = menuView.getIsland();
        MenuIslandUpgrades.View view = (MenuIslandUpgrades.View) menuView;
        SuperiorPlayer clickedPlayer = plugin.getPlayers().getSuperiorPlayer(context.getPlayer());

        UpgradeOffer offer = works.getOffer(island, id);
        if (offer == null)
            return;

        if (BuiltinModules.UPGRADES.getConfiguration().isConfirmClick()) {
            boolean isConfirmation = view.isWaitingForConfirmation(offer.getKey());

            if (isConfirmation && !view.canConfirm())
                return;

            if (!isConfirmation) {
                boolean canStart = works.canStart(island, clickedPlayer, id);
                view.askConfirmation(canStart ? offer.getKey() : null);
                if (!canStart)
                    GameSoundImpl.playSound(context.getPlayer(), getTemplate().failSound);
                menuView.refreshView();
                return;
            }
        }

        view.askConfirmation(null);
        boolean started = works.start(island, clickedPlayer, id);
        GameSoundImpl.playSound(context.getPlayer(), started ? getTemplate().successSound : getTemplate().failSound);
        menuView.refreshView();
    }

    /* ITEMS */

    @Override
    public ItemStack createViewItem() {
        TemplateItem templateItem = getButtonTemplateItem();
        if (templateItem == null)
            return null;

        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        ItemBuilder itemBuilder = templateItem.getBuilder();

        if (getTemplate().id.equals("WORKS")) {
            replaceWorksPlaceholders(itemBuilder);
        } else if (!getTemplate().id.equals("CLOSE")) {
            UpgradeOffer offer = BuiltinModules.UPGRADES.getWorks().getOffer(menuView.getIsland(), getTemplate().id);
            if (offer == null)
                return null;
            buildUpgradeItem(itemBuilder, offer, inventoryViewer);
        }

        return itemBuilder.build(inventoryViewer);
    }

    private void replaceWorksPlaceholders(ItemBuilder itemBuilder) {
        UpgradeWorks works = BuiltinModules.UPGRADES.getWorks();
        List<UpgradeWork> islandWorks = works.getWorks(menuView.getIsland());

        List<String> lines = new ArrayList<>();
        for (UpgradeWork work : islandWorks) {
            for (String line : getTemplate().root.getStringList("texts.work")) {
                lines.add(line.replace("{upgrade}", works.getDisplayName(work.getUpgrade()))
                        .replace("{next}", getLevelText(work.getUpgrade(), work.getLevel()))
                        .replace("{time}", formatTimeLeft(work)));
            }
        }

        itemBuilder.replaceLoreWithLines("{works}", lines.isEmpty() ? Collections.singletonList(getText("no-work", "")) : lines)
                .replaceAll("{active}", String.valueOf(islandWorks.size()))
                .replaceAll("{limit}", String.valueOf(((MenuIslandUpgrades.View) menuView).getMaxWorks()));
    }

    private void buildUpgradeItem(ItemBuilder itemBuilder, UpgradeOffer offer, SuperiorPlayer inventoryViewer) {
        UpgradeWork work = BuiltinModules.UPGRADES.getWorks().getWork(menuView.getIsland(), offer.getId());

        String state = work != null ? "in-progress" : offer.getNextLevel() == null ? "maximum" :
                ((MenuIslandUpgrades.View) menuView).isWaitingForConfirmation(offer.getKey()) ? "confirm" : "available";
        itemBuilder.withLore(getTemplate().root.getStringList("lores." + state));

        String nextLevel = work != null ? work.getLevel() : offer.getNextLevel();
        itemBuilder.replaceAll("{current}", getValueText(offer, offer.getCurrentLevel()))
                .replaceAll("{next}", nextLevel == null ? "" : getValueText(offer, nextLevel));

        if (work != null) {
            itemBuilder.replaceAll("{progress}", getProgressBar(work.getProgress()))
                    .replaceAll("{percent}", String.valueOf((int) (work.getProgress() * 100)))
                    .replaceAll("{time}", formatTimeLeft(work))
                    .replaceAll("{player}", work.getPayerName());
            return;
        }

        if (nextLevel == null)
            return;

        long duration = offer.getRequirements().getDuration();

        itemBuilder.replaceLoreWithLines("{items}", getItemLines(offer, inventoryViewer))
                .replaceLoreWithLines("{permissions}", getPermissionLines(offer, inventoryViewer))
                .replaceLoreWithLines("{warning}", duration <= 0 || BuiltinModules.UPGRADES.getConfiguration().isRefundOnDisband() ?
                        Collections.emptyList() : getTemplate().root.getStringList("texts.no-refund"))
                .replaceAll("{price}", offer.getCosts().stream()
                        .map(cost -> Formatters.NUMBER_FORMATTER.format(cost.getCost())).collect(Collectors.joining(" + ")))
                .replaceAll("{duration}", duration <= 0 ? getText("immediate", "0") :
                        Formatters.TIME_FORMATTER.format(Duration.ofMillis(duration), inventoryViewer.getUserLocale()));
    }

    private List<String> getItemLines(UpgradeOffer offer, SuperiorPlayer inventoryViewer) {
        Player player = inventoryViewer.asPlayer();
        List<String> lines = new ArrayList<>();
        for (ItemCost item : offer.getRequirements().getItems()) {
            int count = player == null ? 0 : item.count(player.getInventory());
            lines.add(getText(count >= item.getAmount() ? "item-met" : "item-missing", "{1} ({2}/{0})")
                    .replace("{0}", String.valueOf(item.getAmount()))
                    .replace("{2}", String.valueOf(count))
                    .replace("{1}", item.getDisplayName()));
        }
        return lines;
    }

    private List<String> getPermissionLines(UpgradeOffer offer, SuperiorPlayer inventoryViewer) {
        List<String> lines = new ArrayList<>();
        offer.getPermissions().forEach((permission, text) -> lines.add(
                getText(inventoryViewer.hasPermission(permission) ? "permission-met" : "permission-missing", "{0}").replace("{0}", text)));

        String failedCheck = offer.getFailedCheck(inventoryViewer);
        if (!failedCheck.isEmpty())
            lines.add(getText("permission-missing", "{0}").replace("{0}", failedCheck));

        return lines;
    }

    private String getText(String key, String def) {
        return getTemplate().root.getString("texts." + key, def);
    }

    private String getLevelText(String id, String level) {
        return id.equals(UpgradeWorks.BANK_ID) ? getText("tier", "{0}").replace("{0}", level) :
                getText("level", "{0}").replace("{0}", level);
    }

    /**
     * What a level gives, such as "16 hoppers", or the number of the level if the item doesn't have "value".
     */
    private String getValueText(UpgradeOffer offer, String level) {
        String valuePath = getTemplate().itemSection.getString("value");
        Upgrade upgrade = valuePath == null ? null : plugin.getUpgrades().getUpgrade(offer.getId());
        Object value = upgrade == null ? null :
                ((SUpgradeLevel) upgrade.getUpgradeLevel(Integer.parseInt(level))).getConfigValue(valuePath);
        return value == null ? getLevelText(offer.getId(), level) :
                getTemplate().itemSection.getString("value-text", "{0}").replace("{0}", value.toString());
    }

    private String getProgressBar(double progress) {
        int length = Math.max(1, Math.min(50, getTemplate().root.getInt("texts.progress-length", 10)));
        int done = (int) (progress * length);
        StringBuilder progressBar = new StringBuilder(getText("progress-done", "&a"));
        for (int i = 0; i < length; ++i) {
            if (i == done)
                progressBar.append(getText("progress-left", "&8"));
            progressBar.append(getText("progress-symbol", "|"));
        }
        return progressBar.toString();
    }

    private String formatTimeLeft(UpgradeWork work) {
        long seconds = (work.getTimeLeft() + 999) / 1000;
        String time = String.format(Locale.ENGLISH, "%02dh %02dm %02ds", seconds / 3600 % 24, seconds / 60 % 60, seconds % 60);
        return seconds < 86400 ? time : (seconds / 86400) + getText("day", "d") + " " + time;
    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<IslandMenuView> {

        private final String id;
        private final ConfigurationSection itemSection;

        /**
         * @param id The name of an upgrade, the id of the bank, or CLOSE and WORKS.
         */
        public Builder(String id, ConfigurationSection itemSection) {
            this.id = id;
            this.itemSection = itemSection;
        }

        @Override
        public MenuTemplateButton<IslandMenuView> build() {
            return new Template(this);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<IslandMenuView> {

        private final String id;
        private final ConfigurationSection itemSection;
        private final ConfigurationSection root;
        @Nullable
        private final GameSound successSound;
        @Nullable
        private final GameSound failSound;

        Template(UpgradeButton.Builder builder) {
            super(builder, UpgradeButton.class, UpgradeButton::new);
            this.id = builder.id;
            this.itemSection = builder.itemSection;
            this.root = itemSection.getRoot();
            this.successSound = MenuParserUtils.getSound(root.getConfigurationSection("success-sound"));
            this.failSound = MenuParserUtils.getSound(root.getConfigurationSection("fail-sound"));
        }

        /**
         * Whether the item shows the time of works.
         */
        public boolean hasWorks(Island island) {
            return this.id.equals("WORKS") || BuiltinModules.UPGRADES.getWorks().getWork(island, this.id) != null;
        }

    }

}
