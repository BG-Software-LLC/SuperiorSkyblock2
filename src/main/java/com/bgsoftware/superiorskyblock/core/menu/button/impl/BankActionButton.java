package com.bgsoftware.superiorskyblock.core.menu.button.impl;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.api.enums.BankAction;
import com.bgsoftware.superiorskyblock.api.island.Island;
import com.bgsoftware.superiorskyblock.api.island.bank.BankTransaction;
import com.bgsoftware.superiorskyblock.api.menu.button.MenuTemplateButton;
import com.bgsoftware.superiorskyblock.api.menu.button.click.ButtonClickContext;
import com.bgsoftware.superiorskyblock.api.world.GameSound;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import com.bgsoftware.superiorskyblock.core.GameSoundImpl;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.itemstack.ItemBuilder;
import com.bgsoftware.superiorskyblock.core.menu.MenuActions;
import com.bgsoftware.superiorskyblock.core.menu.Menus;
import com.bgsoftware.superiorskyblock.core.menu.TemplateItem;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuTemplateButton;
import com.bgsoftware.superiorskyblock.core.menu.button.AbstractMenuViewButton;
import com.bgsoftware.superiorskyblock.core.menu.button.MenuTemplateButtonImpl;
import com.bgsoftware.superiorskyblock.core.menu.impl.MenuIslandBank;
import com.bgsoftware.superiorskyblock.core.menu.parser.MenuParserUtils;
import com.bgsoftware.superiorskyblock.core.menu.view.MenuViewWrapper;
import com.bgsoftware.superiorskyblock.core.menu.view.args.IslandViewArgs;
import com.bgsoftware.superiorskyblock.core.menu.view.impl.IslandMenuView;
import com.bgsoftware.superiorskyblock.core.messages.Message;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;
import com.bgsoftware.superiorskyblock.module.BuiltinModules;
import com.bgsoftware.superiorskyblock.module.bank.BankModule;
import com.bgsoftware.superiorskyblock.module.bank.BankTier;
import com.bgsoftware.superiorskyblock.module.upgrades.works.UpgradeWorks;
import com.bgsoftware.superiorskyblock.player.SignInput;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * All the buttons of the bank menus, except for the logs. What they do is decided by "action" in their item.
 */
public class BankActionButton extends AbstractMenuViewButton<IslandMenuView> {

    // Limits the digits as well, numbers such as 1e999999999 would freeze the server when they are formatted.
    private static final Pattern AMOUNT_PATTERN = Pattern.compile("\\d{1,15}(\\.\\d{1,2})?");

    public static final Comparator<BankTransaction> NEWEST_FIRST = Comparator.comparingLong(BankTransaction::getTime)
            .thenComparingInt(BankTransaction::getPosition).reversed();

    private BankActionButton(AbstractMenuTemplateButton<IslandMenuView> templateButton, IslandMenuView menuView) {
        super(templateButton, menuView);
    }

    @Override
    public Template getTemplate() {
        return (Template) super.getTemplate();
    }

    /* CLICKS */

    @Override
    public void onButtonClick(ButtonClickContext<IslandMenuView> context) {
        Template template = getTemplate();
        Island island = menuView.getIsland();
        SuperiorPlayer clickedPlayer = plugin.getPlayers().getSuperiorPlayer(context.getPlayer());

        switch (template.action) {
            case CLOSE:
                menuView.forceCloseView();
                break;
            case OPEN_LOGS:
                menuView.setPreviousMove(false);
                plugin.getMenus().openBankLogs(clickedPlayer, MenuViewWrapper.fromView(menuView), island);
                break;
            case OPEN_DEPOSIT:
                openMenu(Menus.MENU_BANK_DEPOSIT, clickedPlayer);
                break;
            case OPEN_WITHDRAW:
                openMenu(Menus.MENU_BANK_WITHDRAW, clickedPlayer);
                break;
            case DEPOSIT:
                deposit(clickedPlayer, getPercentageOf(getPlayerBalance(clickedPlayer)));
                break;
            case WITHDRAW:
                withdraw(clickedPlayer, getPercentageOf(island.getIslandBank().getBalance()));
                break;
            case DEPOSIT_CUSTOM:
                askAmount(context.getPlayer(), clickedPlayer, Message.BANK_DEPOSIT_CUSTOM, amount -> deposit(clickedPlayer, amount));
                break;
            case WITHDRAW_CUSTOM:
                askAmount(context.getPlayer(), clickedPlayer, Message.BANK_WITHDRAW_CUSTOM, amount -> withdraw(clickedPlayer, amount));
                break;
            case UPGRADE:
                if (getNextTier() != null) {
                    boolean started = BuiltinModules.UPGRADES.getWorks().start(island, clickedPlayer, UpgradeWorks.BANK_ID);
                    GameSoundImpl.playSound(context.getPlayer(), started ? template.successSound : template.failSound);
                }
                break;
        }
    }

    private void openMenu(MenuIslandBank menu, SuperiorPlayer superiorPlayer) {
        menuView.setPreviousMove(false);
        menu.createView(superiorPlayer, new IslandViewArgs(menuView.getIsland()), menuView);
    }

    private void deposit(SuperiorPlayer superiorPlayer, BigDecimal amount) {
        BankTransaction bankTransaction = menuView.getIsland().getIslandBank().depositMoney(superiorPlayer, amount);
        MenuActions.handleDeposit(superiorPlayer, menuView.getIsland(), bankTransaction,
                getTemplate().successSound, getTemplate().failSound, amount);
    }

    private void withdraw(SuperiorPlayer superiorPlayer, BigDecimal amount) {
        BankTransaction bankTransaction = menuView.getIsland().getIslandBank().withdrawMoney(superiorPlayer, amount, null);
        MenuActions.handleWithdraw(superiorPlayer, menuView.getIsland(), bankTransaction,
                getTemplate().successSound, getTemplate().failSound, amount);
    }

    private void askAmount(Player player, SuperiorPlayer superiorPlayer, Message chatMessage, Consumer<BigDecimal> onAmount) {
        menuView.forceCloseView();

        Consumer<String> onInput = text -> {
            if (!player.isOnline())
                return;

            // Nothing was written: the player changed their mind.
            if (!text.isEmpty()) {
                BigDecimal amount = parseAmount(text);
                if (amount == null) {
                    Message.INVALID_AMOUNT.send(superiorPlayer, text);
                } else {
                    onAmount.accept(amount);
                }
            }

            menuView.refreshView();
        };

        SignInput.openOrUseChat(player, getTemplate().signLines, () -> chatMessage.send(superiorPlayer), onInput);
    }

    @Nullable
    public static BigDecimal parseAmount(String text) {
        // Players write 1 000 000 as well. Commas are refused: they are decimals for some, thousands for others.
        String amount = text.replaceAll("[\\s\\u00A0\\u202F]", "");
        return AMOUNT_PATTERN.matcher(amount).matches() ? new BigDecimal(amount) : null;
    }

    /* ITEMS */

    @Nullable
    private BankTier getNextTier() {
        return BuiltinModules.BANK.getConfiguration().getNextTier(menuView.getIsland().getIslandBank().getTier());
    }

    @Override
    public ItemStack createViewItem() {
        Template template = getTemplate();
        BankTier nextTier = template.action == Action.UPGRADE ? getNextTier() : null;

        TemplateItem templateItem = template.action == Action.UPGRADE && nextTier == null && template.maxTierItem != null ?
                template.maxTierItem : getButtonTemplateItem();
        if (templateItem == null)
            return null;

        SuperiorPlayer inventoryViewer = menuView.getInventoryViewer();
        Locale locale = inventoryViewer.getUserLocale();
        ItemBuilder itemBuilder = templateItem.getBuilder();

        replaceBankPlaceholders(itemBuilder, inventoryViewer, locale);
        if (nextTier != null)
            replaceNextTierPlaceholders(itemBuilder, nextTier, inventoryViewer);

        return itemBuilder.build(inventoryViewer);
    }

    private void replaceBankPlaceholders(ItemBuilder itemBuilder, SuperiorPlayer inventoryViewer, Locale locale) {
        Island island = menuView.getIsland();
        BankModule.Configuration configuration = BuiltinModules.BANK.getConfiguration();
        BigDecimal balance = island.getIslandBank().getBalance();
        BankTier tier = configuration.getTier(island.getIslandBank().getTier());

        replace(itemBuilder, "{balance}", () -> formatMoney(balance));
        replace(itemBuilder, "{limit}", () -> formatLimit(island.getBankLimit()));
        replace(itemBuilder, "{tier}", () -> island.getIslandBank().getTier());
        replace(itemBuilder, "{money}", () -> formatMoney(getPlayerBalance(inventoryViewer)));
        replace(itemBuilder, "{amount}", () -> formatMoney(getPercentageOf(
                getTemplate().action == Action.WITHDRAW ? balance : getPlayerBalance(inventoryViewer))));
        replace(itemBuilder, "{interest-rate}", () -> tier == null ? "0" : Formatters.NUMBER_FORMATTER.format(tier.getInterestRate()));
        replace(itemBuilder, "{interest-cap}", () -> tier == null ? "0" : formatLimit(tier.getInterestCap()));
        replace(itemBuilder, "{max-interest}", () -> tier == null ? "0" : tier.getInterestCap().signum() < 0 ?
                getTemplate().unlimitedText : formatMoney(tier.calculateInterest(tier.getInterestCap(), true)));
        replace(itemBuilder, "{next-interest}", () -> formatMoney(getNextInterest(island, configuration, tier, balance)));
        replace(itemBuilder, "{interest-interval}", () -> Formatters.TIME_FORMATTER.format(
                Duration.ofSeconds(configuration.getBankInterestInterval()), locale));
        replace(itemBuilder, "{interest-time}", () -> {
            if (!configuration.isBankInterestEnabled())
                return "-";
            long seconds = Math.max(0, island.getNextInterest());
            return String.format(Locale.ENGLISH, "%02dh %02dm %02ds", seconds / 3600, seconds / 60 % 60, seconds % 60);
        });
        replace(itemBuilder, "{last-interest}", () -> formatMoney(island.getIslandBank().getAllTransactions().stream()
                .filter(transaction -> transaction.getAction() == BankAction.INTEREST_COMPLETED)
                .min(NEWEST_FIRST).map(BankTransaction::getAmount).orElse(BigDecimal.ZERO)));

        if (contains(itemBuilder, "{transactions}"))
            itemBuilder.replaceLoreWithLines("{transactions}", getLatestTransactions(island, locale));
    }

    private void replaceNextTierPlaceholders(ItemBuilder itemBuilder, BankTier nextTier, SuperiorPlayer inventoryViewer) {
        replace(itemBuilder, "{next-tier}", nextTier::getId);
        replace(itemBuilder, "{price}", () -> formatMoney(nextTier.getUpgradeCost()));
        replace(itemBuilder, "{next-limit}", () -> formatLimit(nextTier.getCapacity()));
        replace(itemBuilder, "{next-interest-rate}", () -> Formatters.NUMBER_FORMATTER.format(nextTier.getInterestRate()));
        replace(itemBuilder, "{next-interest-cap}", () -> formatLimit(nextTier.getInterestCap()));

        if (contains(itemBuilder, "{requirements}")) {
            ConfigurationSection itemSection = getTemplate().itemSection;
            itemBuilder.replaceLoreWithLines("{requirements}", nextTier.getRequiredPermissions().isEmpty() ?
                    Collections.singletonList(itemSection.getString("no-requirements", "")) :
                    nextTier.getRequiredPermissions().entrySet().stream()
                            .map(entry -> (inventoryViewer.hasPermission(entry.getKey()) ?
                                    itemSection.getString("requirement-met", "&a{0}") :
                                    itemSection.getString("requirement-missing", "&c{0}")).replace("{0}", entry.getValue()))
                            .collect(Collectors.toList()));
        }
    }

    private List<String> getLatestTransactions(Island island, Locale locale) {
        ConfigurationSection itemSection = getTemplate().itemSection;

        List<String> lines = island.getIslandBank().getAllTransactions().stream()
                // The upgrades are paid by the players, they don't change the balance of the bank.
                .filter(transaction -> transaction.getAction().name().endsWith("_COMPLETED") &&
                        transaction.getAction() != BankAction.UPGRADE_COMPLETED)
                .sorted(NEWEST_FIRST)
                .limit(Math.max(0, itemSection.getInt("transactions-amount", 4)))
                .map(transaction -> (transaction.getAction() == BankAction.WITHDRAW_COMPLETED ?
                        itemSection.getString("transaction-withdraw", "&c- {amount}") :
                        itemSection.getString("transaction-deposit", "&a+ {amount}"))
                        .replace("{amount}", formatMoney(transaction.getAmount()))
                        .replace("{time}", formatTimeSince(transaction.getTime(), locale)))
                .collect(Collectors.toList());

        return lines.isEmpty() ? Collections.singletonList(itemSection.getString("no-transactions", "")) : lines;
    }

    private static BigDecimal getNextInterest(Island island, BankModule.Configuration configuration,
                                              @Nullable BankTier tier, BigDecimal balance) {
        if (tier == null || !configuration.isBankInterestEnabled())
            return BigDecimal.ZERO;

        BigDecimal interest = tier.calculateInterest(balance, configuration.isPayInterestAboveCap());
        BigDecimal bankLimit = island.getBankLimit();
        return bankLimit.compareTo(IslandUpgradeConstants.NO_BANK_LIMIT_VALUE) <= 0 ? interest :
                interest.min(bankLimit.subtract(balance)).max(BigDecimal.ZERO);
    }

    private static BigDecimal getPlayerBalance(SuperiorPlayer superiorPlayer) {
        try {
            return plugin.getProviders().getBankEconomyProvider().getBalance(superiorPlayer);
        } catch (Throwable error) {
            // The transaction itself reports the problem to the player and to the console.
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal getPercentageOf(BigDecimal money) {
        // All the money must stay exact, the balance of the bank has more decimals.
        return getTemplate().percentage.compareTo(BigDecimal.ONE) >= 0 ? money :
                money.multiply(getTemplate().percentage).setScale(2, RoundingMode.DOWN);
    }

    private String formatLimit(BigDecimal limit) {
        return limit.signum() < 0 ? getTemplate().unlimitedText : formatMoney(limit);
    }

    private static String formatMoney(BigDecimal money) {
        return Formatters.NUMBER_FORMATTER.format(money);
    }

    /**
     * Only with the largest unit: "2 hours" and not "2 hours, 3 minutes, 10 seconds".
     */
    public static String formatTimeSince(long time, Locale locale) {
        Duration duration = Duration.ofMillis(Math.max(0, System.currentTimeMillis() - time));
        Duration rounded = Stream.of(Duration.ofDays(duration.toDays()), Duration.ofHours(duration.toHours()),
                        Duration.ofMinutes(duration.toMinutes()))
                .filter(value -> !value.isZero()).findFirst().orElse(Duration.ofSeconds(duration.getSeconds()));
        return Formatters.TIME_FORMATTER.format(rounded, locale);
    }

    private static boolean contains(ItemBuilder itemBuilder, String placeholder) {
        return (itemBuilder.hasDisplayName() && itemBuilder.getDisplayName().contains(placeholder)) ||
                (itemBuilder.hasLore() && itemBuilder.getLore().stream().anyMatch(line -> line.contains(placeholder)));
    }

    // Some of the values need the economy or the database, so we only ask for them if they are used.
    private static void replace(ItemBuilder itemBuilder, String placeholder, Supplier<String> value) {
        if (contains(itemBuilder, placeholder))
            itemBuilder.replaceAll(placeholder, value.get());
    }

    public enum Action {

        NONE,
        CLOSE,
        DEPOSIT,
        DEPOSIT_CUSTOM,
        OPEN_DEPOSIT,
        OPEN_LOGS,
        OPEN_WITHDRAW,
        UPGRADE,
        WITHDRAW,
        WITHDRAW_CUSTOM

    }

    public static class Builder extends AbstractMenuTemplateButton.AbstractBuilder<IslandMenuView> {

        private final String fileName;
        private final Action action;
        private final ConfigurationSection itemSection;

        public Builder(String fileName, Action action, ConfigurationSection itemSection) {
            this.fileName = fileName;
            this.action = action;
            this.itemSection = itemSection;
        }

        @Override
        public MenuTemplateButton<IslandMenuView> build() {
            return new Template(this);
        }

    }

    public static class Template extends MenuTemplateButtonImpl<IslandMenuView> {

        private final Action action;
        private final ConfigurationSection itemSection;
        private final BigDecimal percentage;
        private final List<String> signLines;
        private final String unlimitedText;
        @Nullable
        private final TemplateItem maxTierItem;
        @Nullable
        private final GameSound successSound;
        @Nullable
        private final GameSound failSound;

        Template(BankActionButton.Builder builder) {
            super(builder, BankActionButton.class, BankActionButton::new);
            this.action = builder.action;
            this.itemSection = builder.itemSection;
            this.percentage = BigDecimal.valueOf(itemSection.getDouble("percentage", 100D)).movePointLeft(2).max(BigDecimal.ZERO);
            this.signLines = itemSection.getStringList("sign-lines").stream()
                    .map(Formatters.COLOR_FORMATTER::format).collect(Collectors.toList());
            this.unlimitedText = itemSection.getRoot().getString("unlimited", "-");
            this.maxTierItem = MenuParserUtils.getItemStack(builder.fileName, itemSection.getConfigurationSection("max-tier"));
            this.successSound = MenuParserUtils.getSound(itemSection.getConfigurationSection("success-sound"));
            this.failSound = MenuParserUtils.getSound(itemSection.getConfigurationSection("fail-sound"));
        }

    }

}
