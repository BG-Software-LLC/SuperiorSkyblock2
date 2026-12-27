package com.bgsoftware.superiorskyblock.external.profiles;

import com.bgsoftware.superiorskyblock.api.player.inventory.ClearAction;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What profiles that are not active must receive when they are loaded, because the money and the inventory
 * of the account belong to its active profile. The file is saved on every change.
 */
class PendingActions {

    private final File file;
    private final YamlConfiguration config;

    PendingActions(File dataFolder) {
        this.file = new File(dataFolder, "profiles-pending.yml");
        this.config = YamlConfiguration.loadConfiguration(this.file);
    }

    synchronized void addMoney(UUID profileUUID, BigDecimal amount, boolean isBankEconomy) {
        String path = getMoneyPath(profileUUID, isBankEconomy);
        this.config.set(path, new BigDecimal(this.config.getString(path, "0")).add(amount).toPlainString());
        if (!save())
            Log.error("The profile ", profileUUID, " will lose ", amount, " if the server stops before the file is saved.");
    }

    synchronized BigDecimal takeMoney(UUID profileUUID, boolean isBankEconomy) {
        String path = getMoneyPath(profileUUID, isBankEconomy);
        String amount = this.config.getString(path);
        if (amount == null)
            return BigDecimal.ZERO;

        this.config.set(path, null);
        if (save())
            return new BigDecimal(amount);

        // Giving money that is still in the file would give it twice.
        this.config.set(path, amount);
        return BigDecimal.ZERO;
    }

    synchronized void addClearActions(UUID profileUUID, Collection<ClearAction> clearActions) {
        Set<String> names = new LinkedHashSet<>(this.config.getStringList(profileUUID + ".clear"));
        clearActions.forEach(clearAction -> names.add(clearAction.getName()));
        this.config.set(profileUUID + ".clear", new LinkedList<>(names));
        save();
    }

    synchronized List<ClearAction> takeClearActions(UUID profileUUID) {
        List<ClearAction> clearActions = new LinkedList<>();
        if (!this.config.contains(profileUUID + ".clear"))
            return clearActions;

        for (String name : this.config.getStringList(profileUUID + ".clear")) {
            ClearAction clearAction = ClearAction.getByNameOrNull(name);
            if (clearAction != null)
                clearActions.add(clearAction);
        }

        this.config.set(profileUUID + ".clear", null);
        save();

        return clearActions;
    }

    synchronized void remove(UUID profileUUID) {
        if (this.config.contains(profileUUID.toString())) {
            this.config.set(profileUUID.toString(), null);
            save();
        }
    }

    private boolean save() {
        try {
            this.config.save(this.file);
            return true;
        } catch (IOException error) {
            Log.error(error, "An unexpected error occurred while saving ", this.file.getName(), ":");
            return false;
        }
    }

    private static String getMoneyPath(UUID profileUUID, boolean isBankEconomy) {
        return profileUUID + (isBankEconomy ? ".bank-money" : ".money");
    }

}
