package com.bgsoftware.superiorskyblock.module.upgrades.works;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * An upgrade that was paid and is not finished yet.
 * Everything is kept here, so the works don't change when the config does.
 */
public class UpgradeWork {

    private final String upgrade;
    private final String level;
    private final long startTime;
    private final long endTime;
    private final UUID payer;
    private final String payerName;
    private final BigDecimal money;
    private final List<ItemCost> items;
    private final List<String> commands;

    public UpgradeWork(String upgrade, String level, long startTime, long endTime, UUID payer, String payerName,
                       BigDecimal money, List<ItemCost> items, List<String> commands) {
        this.upgrade = upgrade;
        this.level = level;
        this.startTime = startTime;
        this.endTime = endTime;
        this.payer = payer;
        this.payerName = payerName;
        this.money = money;
        this.items = Collections.unmodifiableList(items);
        this.commands = Collections.unmodifiableList(commands);
    }

    public static byte[] serialize(List<UpgradeWork> works) {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("works", works.stream().map(UpgradeWork::toMap).collect(Collectors.toList()));
        return cfg.saveToString().getBytes(StandardCharsets.UTF_8);
    }

    public static List<UpgradeWork> deserialize(byte[] data) throws InvalidConfigurationException {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.loadFromString(new String(data, StandardCharsets.UTF_8));
        return cfg.getMapList("works").stream().map(UpgradeWork::fromMap).collect(Collectors.toList());
    }

    public static byte[] serializeItems(List<ItemCost> items) {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("items", items.stream().map(ItemCost::toConfig).collect(Collectors.toList()));
        return cfg.saveToString().getBytes(StandardCharsets.UTF_8);
    }

    public static List<ItemCost> deserializeItems(byte[] data) throws InvalidConfigurationException {
        YamlConfiguration cfg = new YamlConfiguration();
        cfg.loadFromString(new String(data, StandardCharsets.UTF_8));
        return itemsFromList(cfg.getMapList("items"));
    }

    private Map<String, Object> toMap() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("upgrade", this.upgrade);
        values.put("level", this.level);
        values.put("start", String.valueOf(this.startTime));
        values.put("end", String.valueOf(this.endTime));
        values.put("payer", this.payer.toString());
        values.put("payer-name", this.payerName);
        values.put("money", this.money.toPlainString());
        values.put("items", this.items.stream().map(ItemCost::toConfig).collect(Collectors.toList()));
        values.put("commands", new ArrayList<>(this.commands));
        return values;
    }

    private static UpgradeWork fromMap(Map<?, ?> values) {
        return new UpgradeWork(values.get("upgrade").toString(), values.get("level").toString(),
                Long.parseLong(values.get("start").toString()), Long.parseLong(values.get("end").toString()),
                UUID.fromString(values.get("payer").toString()), values.get("payer-name").toString(),
                new BigDecimal(values.get("money").toString()), itemsFromList((List<?>) values.get("items")),
                ((List<?>) values.get("commands")).stream().map(String::valueOf).collect(Collectors.toList()));
    }

    private static List<ItemCost> itemsFromList(List<?> values) {
        List<ItemCost> items = new ArrayList<>();
        for (Object value : values) {
            ItemCost itemCost = ItemCost.fromConfig((Map<?, ?>) value);
            // The item doesn't exist in this Minecraft version, it must not prevent the works from ending.
            if (itemCost != null)
                items.add(itemCost);
        }
        return items;
    }

    public UpgradeWork withEndTime(long endTime) {
        return new UpgradeWork(this.upgrade, this.level, this.startTime, endTime, this.payer, this.payerName,
                this.money, this.items, this.commands);
    }

    public String getUpgrade() {
        return this.upgrade;
    }

    /**
     * The level, or the tier of the bank, that the island has once the works are finished.
     */
    public String getLevel() {
        return this.level;
    }

    public long getEndTime() {
        return this.endTime;
    }

    public long getTimeLeft() {
        return Math.max(0L, this.endTime - System.currentTimeMillis());
    }

    /**
     * Between 0 and 1.
     */
    public double getProgress() {
        double duration = Math.max(1L, this.endTime - this.startTime);
        return Math.max(0D, Math.min(1D, (System.currentTimeMillis() - this.startTime) / duration));
    }

    public UUID getPayer() {
        return this.payer;
    }

    public String getPayerName() {
        return this.payerName;
    }

    public BigDecimal getMoney() {
        return this.money;
    }

    public List<ItemCost> getItems() {
        return this.items;
    }

    public List<String> getCommands() {
        return this.commands;
    }

}
