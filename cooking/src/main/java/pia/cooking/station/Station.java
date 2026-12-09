package pia.cooking.station;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import pia.cooking.kitchen.Recipe;

import java.util.Arrays;
import java.util.List;

final class Station implements InventoryHolder {
    final Block block;
    final StationType type;
    final Inventory inventory;
    CookBatch<ItemStack, Recipe> batch;
    ItemDisplay display;
    boolean starting;

    Station(Block block, StationType type) {
        this.block = block;
        this.type = type;
        inventory = Bukkit.createInventory(this, type.layout().size(), Component.text(type.name()));
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    ItemStack[] ingredients() {
        return Arrays.copyOf(inventory.getContents(), type.layout().ingredients());
    }

    ItemStack output() {
        return inventory.getItem(type.layout().output());
    }

    boolean cooking() {
        return batch != null && empty(output());
    }

    void detach() {
        List.copyOf(inventory.getViewers()).forEach(HumanEntity::closeInventory);
        if (display != null) {
            display.remove();
            display = null;
        }
    }

    static boolean empty(ItemStack stack) {
        return stack == null || stack.isEmpty();
    }
}
