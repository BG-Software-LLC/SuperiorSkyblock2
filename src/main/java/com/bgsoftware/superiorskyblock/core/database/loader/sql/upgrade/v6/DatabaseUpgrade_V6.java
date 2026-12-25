package com.bgsoftware.superiorskyblock.core.database.loader.sql.upgrade.v6;

import com.bgsoftware.common.databasebridge.sql.transaction.CustomSQLDatabaseTransaction;
import com.bgsoftware.superiorskyblock.core.database.sql.DBSession;
import com.bgsoftware.superiorskyblock.island.upgrade.IslandUpgradeConstants;

import java.util.Collections;
import java.util.concurrent.ExecutionException;

public class DatabaseUpgrade_V6 implements Runnable {

    public static final DatabaseUpgrade_V6 INSTANCE = new DatabaseUpgrade_V6();

    private DatabaseUpgrade_V6() {

    }

    @Override
    public void run() {
        DBSession.addColumn("islands_settings", "experience_drops_multiplier", "DECIMAL");

        try {
            DBSession.execute(Collections.singletonList(new CustomSQLDatabaseTransaction(
                    "UPDATE {prefix}islands_settings SET experience_drops_multiplier=?"
            ).bindObject(IslandUpgradeConstants.SYNCED_VALUE))).get();
        } catch (InterruptedException | ExecutionException ignored) {
        }
    }

}
