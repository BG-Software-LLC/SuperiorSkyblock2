package com.bgsoftware.superiorskyblock.core.menu.parser;

import com.bgsoftware.superiorskyblock.core.logging.Log;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Menus with "rows", where every item has its own slots, instead of a "pattern" with characters.
 * They are converted into a pattern when they are parsed. This is only done in memory, the files never change.
 */
public class MenuRowsParser {

    // Characters for private use, so they cannot collide with anything written in the file.
    private static final char EMPTY_SLOT = '\uE000';

    private MenuRowsParser() {

    }

    public static void convertToPattern(String fileName, YamlConfiguration cfg) {
        if (!cfg.contains("rows"))
            return;

        int rows = cfg.getInt("rows");
        if (rows < 1 || rows > 6) {
            Log.warnFromFile(fileName, "Invalid rows '", cfg.get("rows"), "', it must be between 1 and 6.");
            rows = Math.max(1, Math.min(6, rows));
        }

        char[] slots = new char[rows * 9];
        Arrays.fill(slots, EMPTY_SLOT);
        char nextChar = EMPTY_SLOT + 1;

        ConfigurationSection itemsSection = cfg.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String itemId : new ArrayList<>(itemsSection.getKeys(false))) {
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(itemId);
                if (itemSection == null)
                    continue;

                char itemChar = nextChar++;

                for (int slot : parseSlots(fileName, itemSection)) {
                    if (slot < 0 || slot >= slots.length) {
                        Log.warnFromFile(fileName, "The slot ", slot, " of the item '", itemId, "' is outside of the menu (0-",
                                slots.length - 1, "), skipping...");
                    } else if (slots[slot] != EMPTY_SLOT) {
                        Log.warnFromFile(fileName, "The slot ", slot, " of the item '", itemId, "' is already used, skipping...");
                    } else {
                        slots[slot] = itemChar;
                    }
                }

                setItem(cfg, itemChar, itemSection);
                setPagedButton(cfg, itemChar, itemSection.getString("action", ""));

                // Buttons that other menus define at the root of the file, such as "previous-page: 'my-item'".
                for (String key : new ArrayList<>(cfg.getKeys(false))) {
                    if (!key.equals("title") && !key.equals("type") && itemId.equals(cfg.get(key)))
                        cfg.set(key, String.valueOf(itemChar));
                }
            }
        }

        ConfigurationSection fillSection = cfg.getConfigurationSection("fill");
        if (fillSection != null) {
            setItem(cfg, nextChar, fillSection);
            for (int slot = 0; slot < slots.length; ++slot) {
                if (slots[slot] == EMPTY_SLOT)
                    slots[slot] = nextChar;
            }
        }

        List<String> pattern = new ArrayList<>(rows);
        for (int row = 0; row < rows; ++row)
            pattern.add(new String(slots, row * 9, 9));
        cfg.set("pattern", pattern);
    }

    private static void setItem(YamlConfiguration cfg, char itemChar, ConfigurationSection itemSection) {
        cfg.set("items." + itemChar, itemSection);
        cfg.set("commands." + itemChar, itemSection.getStringList("commands"));
        cfg.set("sounds." + itemChar, itemSection.getConfigurationSection("sound"));
        cfg.set("permissions." + itemChar + ".permission", itemSection.getString("permission"));
        cfg.set("permissions." + itemChar + ".no-access-sound", itemSection.getConfigurationSection("no-access-sound"));
    }

    private static void setPagedButton(YamlConfiguration cfg, char itemChar, String action) {
        switch (action.toUpperCase(Locale.ENGLISH)) {
            case "PREVIOUS_PAGE":
                cfg.set("previous-page", String.valueOf(itemChar));
                break;
            case "NEXT_PAGE":
                cfg.set("next-page", String.valueOf(itemChar));
                break;
            case "BACK":
                cfg.set("back", String.valueOf(itemChar));
                break;
            case "LOGS":
                cfg.set("slots", String.valueOf(itemChar));
                break;
        }
    }

    /**
     * Supports "slot: 11", "slots: '0-8, 17'" and lists with any of these values.
     */
    private static Set<Integer> parseSlots(String fileName, ConfigurationSection itemSection) {
        List<Object> values = new ArrayList<>();
        values.add(itemSection.get("slot"));
        Object slotsValue = itemSection.get("slots");
        if (slotsValue instanceof List) {
            values.addAll((List<?>) slotsValue);
        } else {
            values.add(slotsValue);
        }

        Set<Integer> slots = new LinkedHashSet<>();

        for (Object value : values) {
            if (value == null)
                continue;

            for (String part : value.toString().split(",")) {
                String[] range = part.trim().split("\\s*-\\s*", 2);
                try {
                    int first = Integer.parseInt(range[0]);
                    int last = range.length == 1 ? first : Integer.parseInt(range[1]);
                    // Slots outside of the menu are reported by the caller, we only avoid huge ranges here.
                    for (int slot = first; slot <= last && slot <= 54; ++slot)
                        slots.add(slot);
                    if (first > 54)
                        slots.add(first);
                } catch (NumberFormatException error) {
                    Log.warnFromFile(fileName, "Invalid slot '", part.trim(), "' at ", itemSection.getCurrentPath(), ", skipping...");
                }
            }
        }

        return slots;
    }

}
