package com.bgsoftware.superiorskyblock.module.upgrades.works;

import com.bgsoftware.common.annotations.Nullable;
import com.bgsoftware.superiorskyblock.core.Text;
import com.bgsoftware.superiorskyblock.core.formatting.Formatters;
import com.bgsoftware.superiorskyblock.core.serialization.Serializers;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * An amount of items that players must have in their inventory to start an upgrade.
 * Items must be exactly the same, with their name, lore and data, so items of other plugins are supported.
 */
public class ItemCost {

    // The slots of the inventory without the armor and the offhand.
    private static final int INVENTORY_SLOTS = 36;

    private final ItemStack item;
    private final int amount;
    @Nullable
    private final String name;

    public ItemCost(ItemStack item, int amount, @Nullable String name) {
        this.item = item.clone();
        this.item.setAmount(1);
        this.amount = amount;
        this.name = name;
    }

    /**
     * @return The cost, or null if the values are invalid.
     */
    @Nullable
    public static ItemCost fromConfig(Map<?, ?> values) {
        Object data = values.get("data");
        Object type = values.get("type");
        Object name = values.get("name");
        Object amount = values.containsKey("amount") ? values.get("amount") : 1;

        if (!(amount instanceof Number) || ((Number) amount).intValue() <= 0)
            return null;

        ItemStack item = null;

        if (data != null) {
            try {
                item = Serializers.ITEM_STACK_SERIALIZER.deserialize(data.toString());
            } catch (NumberFormatException ignored) {
                // The data was edited by hand.
            }
        } else if (type != null) {
            Material material = Material.matchMaterial(type.toString().toUpperCase(Locale.ENGLISH));
            item = material == null ? null : new ItemStack(material);
        }

        return item == null || item.getType() == Material.AIR ? null :
                new ItemCost(item, ((Number) amount).intValue(), name == null ? null : name.toString());
    }

    @SuppressWarnings("deprecation")
    public Map<String, Object> toConfig() {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("type", this.item.getType().name());
        values.put("amount", this.amount);
        if (this.name != null)
            values.put("name", this.name);
        if (this.item.hasItemMeta() || this.item.getDurability() != 0)
            values.put("data", Serializers.ITEM_STACK_SERIALIZER.serialize(this.item));
        return values;
    }

    /**
     * Some items cannot be saved, then the data would be lost and another item would be asked.
     */
    public boolean canBeSaved() {
        Map<String, Object> values = toConfig();
        ItemCost loaded = "".equals(values.get("data")) ? null : fromConfig(values);
        return loaded != null && loaded.item.isSimilar(this.item);
    }

    public ItemStack getItem() {
        return this.item.clone();
    }

    public int getAmount() {
        return this.amount;
    }

    public ItemCost withAmount(int amount) {
        return new ItemCost(this.item, amount, this.name);
    }

    public boolean isSimilar(ItemStack itemStack) {
        return this.item.isSimilar(itemStack);
    }

    public String getDisplayName() {
        if (!Text.isBlank(this.name))
            return Formatters.COLOR_FORMATTER.format(this.name);

        return this.item.hasItemMeta() && this.item.getItemMeta().hasDisplayName() ? this.item.getItemMeta().getDisplayName() :
                Formatters.CAPITALIZED_FORMATTER.format(this.item.getType().name());
    }

    public int count(Inventory inventory) {
        int count = 0;
        for (int slot = 0; slot < INVENTORY_SLOTS; ++slot) {
            ItemStack itemStack = inventory.getItem(slot);
            if (itemStack != null && isSimilar(itemStack))
                count += itemStack.getAmount();
        }
        return count;
    }

    /**
     * Takes all the items, or nothing at all.
     *
     * @return The first cost that is missing, or null if all the items were taken.
     */
    @Nullable
    public static ItemCost take(Inventory inventory, List<ItemCost> costs) {
        ItemStack[] items = new ItemStack[INVENTORY_SLOTS];
        for (int slot = 0; slot < items.length; ++slot) {
            ItemStack itemStack = inventory.getItem(slot);
            items[slot] = itemStack == null ? null : itemStack.clone();
        }

        for (ItemCost cost : costs) {
            int left = cost.amount;
            for (int slot = 0; slot < items.length && left > 0; ++slot) {
                if (items[slot] == null || !cost.isSimilar(items[slot]))
                    continue;

                int taken = Math.min(left, items[slot].getAmount());
                left -= taken;
                if (taken == items[slot].getAmount()) {
                    items[slot] = null;
                } else {
                    items[slot].setAmount(items[slot].getAmount() - taken);
                }
            }
            if (left > 0)
                return cost;
        }

        for (int slot = 0; slot < items.length; ++slot)
            inventory.setItem(slot, items[slot]);

        return null;
    }

    /**
     * @return The items that didn't fit in the inventory.
     */
    public static List<ItemCost> give(Inventory inventory, List<ItemCost> costs) {
        List<ItemCost> leftovers = new ArrayList<>();

        for (ItemCost cost : costs) {
            int left = cost.amount;
            while (left > 0) {
                ItemStack itemStack = cost.getItem();
                int stackAmount = Math.min(left, Math.max(1, itemStack.getMaxStackSize()));
                itemStack.setAmount(stackAmount);
                int notAdded = inventory.addItem(itemStack).values().stream().mapToInt(ItemStack::getAmount).sum();
                left -= stackAmount - notAdded;
                if (notAdded > 0)
                    break;
            }
            if (left > 0)
                leftovers.add(cost.withAmount(left));
        }

        return leftovers;
    }

}
