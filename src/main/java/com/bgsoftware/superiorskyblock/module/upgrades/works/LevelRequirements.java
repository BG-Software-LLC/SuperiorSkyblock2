package com.bgsoftware.superiorskyblock.module.upgrades.works;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.core.logging.Log;
import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * What a level needs in addition to its price: items, permissions and the duration of the works.
 */
public class LevelRequirements {

    public static final LevelRequirements EMPTY = new LevelRequirements(0L, Collections.emptyList(), Collections.emptyMap());

    // "j" is for the french word of days.
    private static final Pattern DURATION_PATTERN = Pattern.compile("(\\d{1,9})([djhms])");
    private static final long MAX_DURATION = TimeUnit.DAYS.toMillis(3650);

    private final long duration;
    private final List<ItemCost> items;
    private final Map<String, String> permissions;

    private LevelRequirements(long duration, List<ItemCost> items, Map<String, String> permissions) {
        this.duration = duration;
        this.items = Collections.unmodifiableList(items);
        this.permissions = Collections.unmodifiableMap(permissions);
    }

    /**
     * Returns null if one of the values is invalid: a level must never be free or immediate because of a typo.
     */
    @Nullable
    public static LevelRequirements fromConfig(String fileName, ConfigurationSection section) {
        long duration = section.get("duration") == null ? 0L : parseDuration(section.getString("duration"));
        if (duration < 0) {
            Log.warnFromFile(fileName, "Invalid duration '", section.get("duration"), "' for ", section.getCurrentPath(),
                    ", it must be like 30m, 6h or 2d.");
            return null;
        }

        List<ItemCost> items = parseItems(fileName, section);
        Map<String, String> permissions = parsePermissions(fileName, section);

        return items == null || permissions == null ? null : new LevelRequirements(duration, items, permissions);
    }

    @Nullable
    private static List<ItemCost> parseItems(String fileName, ConfigurationSection section) {
        List<ItemCost> items = new ArrayList<>();

        if (section.get("items") == null)
            return items;

        if (!section.isList("items")) {
            Log.warnFromFile(fileName, section.getCurrentPath(), ".items must be a list.");
            return null;
        }

        for (Object element : section.getList("items")) {
            ItemCost itemCost = element instanceof Map ? ItemCost.fromConfig((Map<?, ?>) element) : null;
            if (itemCost == null) {
                Log.warnFromFile(fileName, "Invalid item in ", section.getCurrentPath(), ".items: ", element);
                return null;
            }
            items.add(itemCost);
        }

        return items;
    }

    /**
     * Every permission is either a string, or a section with "permission" and "text".
     */
    @Nullable
    private static Map<String, String> parsePermissions(String fileName, ConfigurationSection section) {
        Map<String, String> requiredPermissions = new LinkedHashMap<>();

        if (section.get("required-permissions") == null)
            return requiredPermissions;

        if (!section.isList("required-permissions")) {
            Log.warnFromFile(fileName, section.getCurrentPath(), ".required-permissions must be a list.");
            return null;
        }

        for (Object element : section.getList("required-permissions")) {
            Object permission = element instanceof Map ? ((Map<?, ?>) element).get("permission") : element;
            Object text = element instanceof Map ? ((Map<?, ?>) element).get("text") : null;

            if (permission == null || permission.toString().trim().isEmpty()) {
                Log.warnFromFile(fileName, "There is a permission without a name in ",
                        section.getCurrentPath(), ".required-permissions.");
                return null;
            }

            requiredPermissions.put(permission.toString().trim(), text == null ? permission.toString().trim() : text.toString());
        }

        return requiredPermissions;
    }

    /**
     * Supports durations such as 30m, 6h, 2d and 1d12h, or 0 for no duration.
     *
     * @return The duration in milliseconds, or -1 if it is invalid.
     */
    public static long parseDuration(@Nullable String text) {
        String value = text == null ? "" : text.replace(" ", "").toLowerCase(Locale.ENGLISH);
        if (value.equals("0"))
            return 0L;

        Matcher matcher = DURATION_PATTERN.matcher(value);
        long duration = 0L;
        int end = 0;

        while (matcher.find() && matcher.start() == end) {
            end = matcher.end();
            long amount = Long.parseLong(matcher.group(1));
            switch (matcher.group(2)) {
                case "d":
                case "j":
                    duration += TimeUnit.DAYS.toMillis(amount);
                    break;
                case "h":
                    duration += TimeUnit.HOURS.toMillis(amount);
                    break;
                case "m":
                    duration += TimeUnit.MINUTES.toMillis(amount);
                    break;
                default:
                    duration += TimeUnit.SECONDS.toMillis(amount);
                    break;
            }
            if (duration > MAX_DURATION)
                return -1L;
        }

        return end == 0 || end != value.length() ? -1L : duration;
    }

    /**
     * The duration of the works in milliseconds, 0 when the level is given immediately.
     */
    public long getDuration() {
        return this.duration;
    }

    public List<ItemCost> getItems() {
        return this.items;
    }

    /**
     * The permissions with the texts that players see instead of them.
     */
    public Map<String, String> getPermissions() {
        return this.permissions;
    }

}
