package com.bgsoftware.superiorskyblock.core.database.loader.sql.upgrade.v6;

import com.bgsoftware.superiorskyblock.core.database.sql.DBSession;

public class DatabaseUpgrade_V6 implements Runnable {

    public static final DatabaseUpgrade_V6 INSTANCE = new DatabaseUpgrade_V6();

    private DatabaseUpgrade_V6() {

    }

    @Override
    public void run() {
        DBSession.addColumn("islands_banks", "bank_tier", "TEXT");
    }

}
