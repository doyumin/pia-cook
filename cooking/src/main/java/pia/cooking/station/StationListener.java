package pia.cooking.station;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.CauldronLevelChangeEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCreativeEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.event.world.WorldUnloadEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import pia.cooking.hook.Hooks;

import java.util.Arrays;
import java.util.List;

import static pia.cooking.station.Station.empty;

final class StationListener implements Listener {
    private final StationModule module;

    StationListener(StationModule module) {
        this.module = module;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void load(ChunkLoadEvent event) {
        module.load(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void unload(ChunkUnloadEvent event) {
        module.unload(event.getChunk());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void unloadWorld(WorldUnloadEvent event) {
        Arrays.stream(event.getWorld().getLoadedChunks()).forEach(module::unload);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void checkPlace(BlockPlaceEvent event) {
        String id = module.tokenType(event.getItemInHand());
        if (id == null) {
            return;
        }
        Block block = event.getBlockPlaced();
        StationType type = module.type(id);
        if (type == null || event instanceof BlockMultiPlaceEvent || type.material() != block.getType()
                || block.getState(false) instanceof InventoryHolder) {
            event.setCancelled(true);
            message(event.getPlayer(), "이 조리 도구는 설치할 수 없습니다.");
        } else if (!Hooks.island().canPlaceStation(event.getPlayer(), block)) {
            event.setCancelled(true);
            message(event.getPlayer(), "조리 도구를 설치할 권한이 없습니다.");
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void place(BlockPlaceEvent event) {
        if (!event.canBuild()) {
            return;
        }
        Block block = event.getBlockPlaced();
        String id = module.tokenType(event.getItemInHand());
        StationType type = id == null ? null : module.type(id);
        if (type != null) {
            module.place(block, type);
        } else if (event instanceof BlockMultiPlaceEvent multi) {
            multi.getReplacedBlockStates().forEach(state -> module.discard(state.getBlock()));
        } else {
            module.discard(block);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void checkBreak(BlockBreakEvent event) {
        Station station = module.get(event.getBlock());
        if (station == null) {
            return;
        }
        Player player = event.getPlayer();
        if (station.cooking() || station.starting) {
            event.setCancelled(true);
            message(player, "조리가 끝난 뒤 조리 도구를 철거할 수 있습니다.");
        } else if (!Hooks.island().canPlaceStation(player, station.block)) {
            event.setCancelled(true);
            message(player, "조리 도구를 철거할 권한이 없습니다.");
        } else {
            event.setDropItems(false);
            event.setExpToDrop(0);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void breakStation(BlockBreakEvent event) {
        Station station = module.get(event.getBlock());
        if (station == null) {
            return;
        }
        module.discard(station.block);
        if (event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            for (ItemStack ingredient : station.ingredients()) {
                drop(station.block, ingredient);
            }
            drop(station.block, station.output());
            drop(station.block, module.token(station.type));
        }
        station.inventory.clear();
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void blockExplosion(BlockExplodeEvent event) {
        event.blockList().removeIf(block -> module.get(block) != null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void entityExplosion(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> module.get(block) != null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void extend(BlockPistonExtendEvent event) {
        if (module.get(event.getBlock().getRelative(event.getDirection())) != null
                || pistonMovesStation(event.getBlocks(), event.getDirection())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void retract(BlockPistonRetractEvent event) {
        if (pistonMovesStation(event.getBlocks(), event.getDirection().getOppositeFace())) {
            event.setCancelled(true);
        }
    }

    private boolean pistonMovesStation(List<Block> blocks, BlockFace movement) {
        return blocks.stream().anyMatch(block -> module.get(block) != null
                || module.get(block.getRelative(movement)) != null);
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void entityChange(EntityChangeBlockEvent event) {
        if (module.get(event.getBlock()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void cauldronChange(CauldronLevelChangeEvent event) {
        if (module.get(event.getBlock()) != null) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void use(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null
                || event.useInteractedBlock() == Event.Result.DENY) {
            return;
        }
        Station station = module.get(event.getClickedBlock());
        if (station == null || station.block.getType() != station.type.material()) {
            return;
        }
        event.setUseInteractedBlock(Event.Result.DENY);
        event.setUseItemInHand(Event.Result.DENY);
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        if (Hooks.island().canUseStation(event.getPlayer(), station.block)) {
            module.open(station, event.getPlayer());
        } else {
            message(event.getPlayer(), "조리 도구를 사용할 권한이 없습니다.");
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void click(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Station station)) {
            return;
        }
        boolean previouslyCancelled = event.isCancelled();
        event.setCancelled(true);
        if (previouslyCancelled || !(event.getWhoClicked() instanceof Player player) || !canEdit(station, player)
                || event instanceof InventoryCreativeEvent || event.getClick() == ClickType.DOUBLE_CLICK
                || event.getAction() == InventoryAction.COLLECT_TO_CURSOR || event.getClickedInventory() == null) {
            return;
        }
        StationLayout layout = station.type.layout();
        int slot = event.getRawSlot();
        boolean shift = event.getAction() == InventoryAction.MOVE_TO_OTHER_INVENTORY && event.isShiftClick();
        boolean normal = event.getClick() == ClickType.LEFT || event.getClick() == ClickType.RIGHT;
        if (slot >= layout.size()) {
            if (shift && !station.cooking()) {
                shiftIn(station, event);
            } else if (normal && cursorAction(event.getAction())) {
                event.setCancelled(false);
            }
        } else if (slot == layout.output()) {
            if (shift || normal) {
                takeOutput(station, player, shift, event.getClick() == ClickType.RIGHT);
            }
        } else if (slot == layout.button()) {
            if (normal && empty(event.getCursor())) {
                module.start(station, player.getUniqueId(), System.currentTimeMillis());
            }
        } else if (layout.isIngredient(slot) && !station.cooking()) {
            if (shift) {
                shiftOut(station, player.getInventory(), slot);
            } else if (normal && cursorAction(event.getAction())) {
                event.setCancelled(false);
                module.afterVanillaChange(station);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void drag(InventoryDragEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof Station station)) {
            return;
        }
        if (event.isCancelled() || !(event.getWhoClicked() instanceof Player player) || !canEdit(station, player)) {
            event.setCancelled(true);
            return;
        }
        StationLayout layout = station.type.layout();
        boolean touchesTop = false;
        for (int slot : event.getRawSlots()) {
            if (slot < layout.size()) {
                if (!layout.isIngredient(slot) || station.cooking()) {
                    event.setCancelled(true);
                    return;
                }
                touchesTop = true;
            }
        }
        if (!touchesTop) {
            return;
        }
        if (!conservesDragItems(event)) {
            event.setCancelled(true);
            return;
        }
        module.afterVanillaChange(station);
    }

    private boolean conservesDragItems(InventoryDragEvent event) {
        ItemStack before = event.getOldCursor();
        ItemStack after = event.getCursor();
        if (empty(before) || (!empty(after) && !before.isSimilar(after))) {
            return false;
        }
        int placed = 0;
        for (var edit : event.getNewItems().entrySet()) {
            ItemStack original = event.getView().getItem(edit.getKey());
            ItemStack updated = edit.getValue();
            int previousAmount = empty(original) ? 0 : original.getAmount();
            if (!before.isSimilar(updated) || (!empty(original) && !before.isSimilar(original))
                    || updated.getAmount() < previousAmount) {
                return false;
            }
            placed += updated.getAmount() - previousAmount;
        }
        return placed == before.getAmount() - (empty(after) ? 0 : after.getAmount());
    }

    private boolean canEdit(Station station, Player player) {
        return !station.starting && module.get(station.block) == station
                && station.block.getType() == station.type.material()
                && Hooks.island().canUseStation(player, station.block);
    }

    private void shiftIn(Station station, InventoryClickEvent event) {
        ItemStack stack = event.getCurrentItem();
        if (empty(stack)) {
            return;
        }
        int left = StationItems.insert(station.inventory, station.type.layout().ingredients(), stack);
        if (left != stack.getAmount()) {
            event.getClickedInventory().setItem(event.getSlot(), StationItems.amount(stack, left));
            module.changed(station);
        }
    }

    private void shiftOut(Station station, Inventory target, int slot) {
        ItemStack stack = station.inventory.getItem(slot);
        if (empty(stack)) {
            return;
        }
        int left = StationItems.insert(target, target.getStorageContents().length, stack);
        if (left != stack.getAmount()) {
            station.inventory.setItem(slot, StationItems.amount(stack, left));
            module.changed(station);
        }
    }

    private void takeOutput(Station station, Player player, boolean shift, boolean rightClick) {
        ItemStack output = station.output();
        if (empty(output)) {
            return;
        }
        int left;
        if (shift) {
            var target = player.getInventory();
            left = StationItems.insert(target, target.getStorageContents().length, output);
        } else {
            ItemStack cursor = player.getItemOnCursor();
            if (!empty(cursor) && !cursor.isSimilar(output)) {
                return;
            }
            int current = empty(cursor) ? 0 : cursor.getAmount();
            int requested = rightClick ? Math.ceilDiv(output.getAmount(), 2) : output.getAmount();
            int taken = Math.min(requested, output.getMaxStackSize() - current);
            if (taken <= 0) {
                return;
            }
            player.setItemOnCursor(output.asQuantity(current + taken));
            left = output.getAmount() - taken;
        }
        if (left != output.getAmount()) {
            station.inventory.setItem(station.type.layout().output(), StationItems.amount(output, left));
            module.collected(station, player);
        }
    }

    private static boolean cursorAction(InventoryAction action) {
        return switch (action) {
            case NOTHING, PICKUP_ALL, PICKUP_SOME, PICKUP_HALF, PICKUP_ONE,
                    PLACE_ALL, PLACE_SOME, PLACE_ONE, SWAP_WITH_CURSOR -> true;
            default -> false;
        };
    }

    private static void drop(Block block, ItemStack stack) {
        if (!empty(stack)) {
            block.getWorld().dropItemNaturally(block.getLocation().add(0.5, 0.5, 0.5), stack);
        }
    }

    private static void message(Player player, String text) {
        player.sendMessage(Component.text(text, NamedTextColor.RED));
    }
}
