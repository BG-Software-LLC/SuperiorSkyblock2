package com.bgsoftware.superiorskyblock.external.economy;

import com.bgsoftware.superiorskyblock.api.hooks.EconomyProvider;
import com.bgsoftware.superiorskyblock.api.wrappers.SuperiorPlayer;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import java.util.OptionalLong;
import java.util.UUID;

/**
 * Economies that are used directly and not through Vault, so players can use any of their currencies.
 * They are called with reflection: some of them require newer Java versions than ours or do not publish their API.
 */
public class EconomyProvider_External implements EconomyProvider {

    private static final BigDecimal MAX_INT = BigDecimal.valueOf(Integer.MAX_VALUE);
    private static final BigDecimal MAX_LONG = BigDecimal.valueOf(Long.MAX_VALUE);
    private static final BigDecimal MAX_DOUBLE = BigDecimal.valueOf(Double.MAX_VALUE);

    private final Currency currency;
    private final boolean requiresOnlinePlayer;
    private final int decimals;
    private final BigDecimal maxBalance;

    private EconomyProvider_External(Currency currency, boolean requiresOnlinePlayer, int decimals, BigDecimal maxBalance) {
        this.currency = currency;
        this.requiresOnlinePlayer = requiresOnlinePlayer;
        this.decimals = decimals;
        this.maxBalance = maxBalance;
    }

    /**
     * @param plugin     The economy plugin. It must be enabled.
     * @param currencyId The id of the currency, for plugins that have more than one.
     * @throws IllegalArgumentException If the plugin is not supported, or if the currency doesn't exist.
     */
    public static EconomyProvider create(Plugin plugin, String currencyId) throws ReflectiveOperationException {
        switch (plugin.getName().toLowerCase(Locale.ENGLISH)) {
            case "playerpoints":
                return createPlayerPoints(plugin);
            case "tokenmanager":
                return createTokenManager(plugin);
            case "coinsengine":
                return createCoinsEngine(plugin, currencyId);
            case "excellenteconomy":
                return createExcellentEconomy(plugin, currencyId);
            case "ecobits":
                return createEcoBits(plugin, currencyId);
            default:
                throw new IllegalArgumentException("this plugin is not supported directly, try Vault:" + plugin.getName());
        }
    }

    private static EconomyProvider createPlayerPoints(Plugin plugin) throws ReflectiveOperationException {
        Object api = plugin.getClass().getMethod("getAPI").invoke(plugin);
        Class<?> apiClass = getClass(plugin, "org.black_ixx.playerpoints.PlayerPointsAPI");
        Method look = apiClass.getMethod("look", UUID.class);
        Method give = apiClass.getMethod("give", UUID.class, int.class);
        Method take = apiClass.getMethod("take", UUID.class, int.class);

        return new EconomyProvider_External(new Currency() {
            @Override
            public Object getBalance(SuperiorPlayer superiorPlayer) throws ReflectiveOperationException {
                return look.invoke(api, superiorPlayer.asOfflinePlayer().getUniqueId());
            }

            @Override
            public void add(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                give.invoke(api, superiorPlayer.asOfflinePlayer().getUniqueId(), amount.intValue());
            }

            @Override
            public void remove(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                take.invoke(api, superiorPlayer.asOfflinePlayer().getUniqueId(), amount.intValue());
            }
        }, false, 0, MAX_INT);
    }

    private static EconomyProvider createTokenManager(Plugin plugin) throws ReflectiveOperationException {
        // The main class of the plugin is the API.
        Class<?> apiClass = getClass(plugin, "me.realized.tokenmanager.api.TokenManager");
        Method getTokens = apiClass.getMethod("getTokens", Player.class);
        Method addTokens = apiClass.getMethod("addTokens", Player.class, long.class);
        Method removeTokens = apiClass.getMethod("removeTokens", Player.class, long.class);

        return new EconomyProvider_External(new Currency() {
            @Override
            public Object getBalance(SuperiorPlayer superiorPlayer) throws ReflectiveOperationException {
                return ((OptionalLong) getTokens.invoke(plugin, superiorPlayer.asPlayer())).orElse(0L);
            }

            @Override
            public void add(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                addTokens.invoke(plugin, superiorPlayer.asPlayer(), amount.longValue());
            }

            @Override
            public void remove(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                removeTokens.invoke(plugin, superiorPlayer.asPlayer(), amount.longValue());
            }
        }, true, 0, MAX_LONG);
    }

    private static EconomyProvider createCoinsEngine(Plugin plugin, String currencyId) throws ReflectiveOperationException {
        Class<?> apiClass = getClass(plugin, "su.nightexpress.coinsengine.api.CoinsEngineAPI");
        checkCurrency(apiClass.getMethod("hasCurrency", String.class).invoke(null, currencyId), currencyId);
        Method getBalance = apiClass.getMethod("getBalance", UUID.class, String.class);
        Method addBalance = apiClass.getMethod("addBalance", UUID.class, String.class, double.class);
        Method removeBalance = apiClass.getMethod("removeBalance", UUID.class, String.class, double.class);

        return new EconomyProvider_External(new Currency() {
            @Override
            public Object getBalance(SuperiorPlayer superiorPlayer) throws ReflectiveOperationException {
                return getBalance.invoke(null, superiorPlayer.asOfflinePlayer().getUniqueId(), currencyId);
            }

            @Override
            public void add(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                addBalance.invoke(null, superiorPlayer.asOfflinePlayer().getUniqueId(), currencyId, amount.doubleValue());
            }

            @Override
            public void remove(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                removeBalance.invoke(null, superiorPlayer.asOfflinePlayer().getUniqueId(), currencyId, amount.doubleValue());
            }
        }, false, 2, MAX_DOUBLE);
    }

    private static EconomyProvider createExcellentEconomy(Plugin plugin, String currencyId) throws ReflectiveOperationException {
        Class<?> apiClass = getClass(plugin, "su.nightexpress.excellenteconomy.api.ExcellentEconomyAPI");
        Object api = Bukkit.getServicesManager().load(apiClass);
        if (api == null)
            throw new IllegalArgumentException("its API is not registered");

        checkCurrency(apiClass.getMethod("hasCurrency", String.class).invoke(api, currencyId), currencyId);
        Method getBalance = apiClass.getMethod("getBalance", Player.class, String.class);
        Method deposit = apiClass.getMethod("deposit", Player.class, String.class, double.class);
        Method withdraw = apiClass.getMethod("withdraw", Player.class, String.class, double.class);

        return new EconomyProvider_External(new Currency() {
            @Override
            public Object getBalance(SuperiorPlayer superiorPlayer) throws ReflectiveOperationException {
                return getBalance.invoke(api, superiorPlayer.asPlayer(), currencyId);
            }

            @Override
            public void add(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                deposit.invoke(api, superiorPlayer.asPlayer(), currencyId, amount.doubleValue());
            }

            @Override
            public void remove(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                withdraw.invoke(api, superiorPlayer.asPlayer(), currencyId, amount.doubleValue());
            }
        }, true, 2, MAX_DOUBLE);
    }

    private static EconomyProvider createEcoBits(Plugin plugin, String currencyId) throws ReflectiveOperationException {
        Class<?> currencyClass = getClass(plugin, "com.willfp.ecobits.currencies.Currency");
        Class<?> utilsClass = getClass(plugin, "com.willfp.ecobits.currencies.CurrencyUtils");
        // The currencies are replaced when EcoBits is reloaded, so we get the currency again every time.
        Method getCurrency = getClass(plugin, "com.willfp.ecobits.currencies.Currencies").getMethod("getByID", String.class);
        checkCurrency(getCurrency.invoke(null, currencyId) != null, currencyId);
        Method getBalance = utilsClass.getMethod("getBalance", OfflinePlayer.class, currencyClass);
        Method adjustBalance = utilsClass.getMethod("adjustBalance", OfflinePlayer.class, currencyClass, BigDecimal.class);

        return new EconomyProvider_External(new Currency() {
            @Override
            public Object getBalance(SuperiorPlayer superiorPlayer) throws ReflectiveOperationException {
                return getBalance.invoke(null, superiorPlayer.asOfflinePlayer(), getCurrency.invoke(null, currencyId));
            }

            @Override
            public void add(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                adjustBalance.invoke(null, superiorPlayer.asOfflinePlayer(), getCurrency.invoke(null, currencyId), amount);
            }

            @Override
            public void remove(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException {
                add(superiorPlayer, amount.negate());
            }
        }, false, 2, MAX_DOUBLE);
    }

    private static Class<?> getClass(Plugin plugin, String className) throws ClassNotFoundException {
        return Class.forName(className, true, plugin.getClass().getClassLoader());
    }

    private static void checkCurrency(Object exists, String currencyId) {
        if (!Boolean.TRUE.equals(exists))
            throw new IllegalArgumentException("it has no currency with the id '" + currencyId + "'");
    }

    @Override
    public BigDecimal getBalance(SuperiorPlayer superiorPlayer) {
        if (this.requiresOnlinePlayer && superiorPlayer.asPlayer() == null)
            return BigDecimal.ZERO;

        try {
            return new BigDecimal(this.currency.getBalance(superiorPlayer).toString()).setScale(this.decimals, RoundingMode.HALF_DOWN);
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }
    }

    @Override
    public EconomyResult depositMoney(SuperiorPlayer superiorPlayer, double amount) {
        return changeBalance(superiorPlayer, amount, true);
    }

    @Override
    public EconomyResult withdrawMoney(SuperiorPlayer superiorPlayer, double amount) {
        return changeBalance(superiorPlayer, amount, false);
    }

    private EconomyResult changeBalance(SuperiorPlayer superiorPlayer, double amount, boolean isDeposit) {
        if (this.requiresOnlinePlayer && superiorPlayer.asPlayer() == null)
            return new EconomyResult("The player is not online");

        BigDecimal oldBalance = getBalance(superiorPlayer);
        BigDecimal moneyToMove = BigDecimal.valueOf(amount).setScale(this.decimals, RoundingMode.DOWN);

        if (isDeposit) {
            moneyToMove = moneyToMove.min(this.maxBalance.subtract(oldBalance));
        } else if (oldBalance.compareTo(moneyToMove) < 0) {
            return new EconomyResult("Not enough money");
        }

        if (moneyToMove.signum() <= 0)
            return new EconomyResult("Couldn't process the transaction");

        try {
            if (isDeposit) {
                this.currency.add(superiorPlayer, moneyToMove);
            } else {
                this.currency.remove(superiorPlayer, moneyToMove);
            }
        } catch (ReflectiveOperationException error) {
            throw new IllegalStateException(error);
        }

        // The other plugin may have moved less money, or refused to move any. Only its balance can be trusted.
        BigDecimal movedMoney = getBalance(superiorPlayer).subtract(oldBalance).abs();

        return movedMoney.signum() == 0 ? new EconomyResult("Couldn't process the transaction") :
                new EconomyResult(movedMoney.doubleValue());
    }

    private interface Currency {

        Object getBalance(SuperiorPlayer superiorPlayer) throws ReflectiveOperationException;

        void add(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException;

        void remove(SuperiorPlayer superiorPlayer, BigDecimal amount) throws ReflectiveOperationException;

    }

}
