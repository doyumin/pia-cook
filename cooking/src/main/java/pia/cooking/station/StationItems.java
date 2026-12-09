package pia.cooking.station;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import static pia.cooking.station.Station.empty;

final class StationItems {
    private StationItems() {
    }

    static ItemStack named(Material material, String name, NamedTextColor color, NamespacedKey model) {
        ItemStack item = ItemStack.of(material);
        var meta = item.getItemMeta();
        meta.itemName(Component.text(name, color));
        if (model != null) {
            meta.setItemModel(model);
        }
        item.setItemMeta(meta);
        return item;
    }

    static ItemStack amount(ItemStack item, int size) {
        return size == 0 ? null : item.asQuantity(size);
    }

    // Both indexed inventories use contiguous storage slots starting at zero.
    static int insert(Inventory inventory, int slots, ItemStack source) {
        int left = source.getAmount();
        for (int i = 0; i < slots && left > 0; i++) {
            ItemStack existing = inventory.getItem(i);
            if (!empty(existing) && existing.isSimilar(source)) {
                int moved = Math.min(left, Math.max(0, limit(inventory, existing) - existing.getAmount()));
                if (moved > 0) {
                    inventory.setItem(i, existing.asQuantity(existing.getAmount() + moved));
                    left -= moved;
                }
            }
        }
        for (int i = 0; i < slots && left > 0; i++) {
            if (empty(inventory.getItem(i))) {
                int moved = Math.min(left, limit(inventory, source));
                inventory.setItem(i, source.asQuantity(moved));
                left -= moved;
            }
        }
        return left;
    }

    static int limit(Inventory inventory, ItemStack stack) {
        return Math.min(inventory.getMaxStackSize(), stack.getMaxStackSize());
    }
}
