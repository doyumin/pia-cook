package pia.cooking.station;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Hopper;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitTask;
import pia.cooking.CookCommand;
import pia.cooking.CookingPlugin;
import pia.cooking.api.CookCollectEvent;
import pia.cooking.api.CookStartEvent;
import pia.cooking.kitchen.CookPlan;

import java.io.File;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static pia.cooking.station.Station.empty;

public final class StationModule {
    private static final List<BlockFace> INLETS = List.of(
            BlockFace.UP, BlockFace.NORTH, BlockFace.EAST, BlockFace.SOUTH, BlockFace.WEST);
    private final CookingPlugin plugin;
    private final NamespacedKey itemKey;
    private final StationStorage storage;
    private final StationListener listener;
    private final Map<String, StationType> types = new HashMap<>();
    private final Map<ChunkKey, Map<Block, Station>> loaded = new HashMap<>();
    private final Set<Station> dirty = new HashSet<>();
    private BukkitTask hopperTask;
    private BukkitTask guiTask;
    private BukkitTask saveTask;

    public StationModule(CookingPlugin plugin) {
        this.plugin = plugin;
        itemKey = new NamespacedKey(plugin, "station_type");
        storage = new StationStorage(plugin);
        listener = new StationListener(this);
    }

    public void enable() {
        File file = new File(plugin.getDataFolder(), "stations.yml");
        if (!file.exists()) {
            plugin.saveResource("stations.yml", false);
        }
        reload();
        Bukkit.getPluginManager().registerEvents(listener, plugin);
        Bukkit.getWorlds().forEach(world -> Arrays.stream(world.getLoadedChunks()).forEach(this::load));
        plugin.commands().register("station", new GiveCommand());
        hopperTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickHoppers, 8, 8);
        guiTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickViewers, 20, 20);
    }

    public void disable() {
        HandlerList.unregisterAll(listener);
        if (hopperTask != null) {
            hopperTask.cancel();
            guiTask.cancel();
        }
        if (saveTask != null) {
            saveTask.cancel();
        }
        flush();
        for (var stations : List.copyOf(loaded.values())) {
            stations.values().forEach(Station::detach);
        }
        loaded.clear();
    }

    public void reload() {
        var root = YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), "stations.yml"))
                .getConfigurationSection("stations");
        if (root == null) {
            plugin.getLogger().warning("stations.yml에서 조리 도구 목록을 찾을 수 없습니다.");
            return;
        }
        Map<String, StationType> next = new HashMap<>();
        for (String id : root.getKeys(false)) {
            try {
                var section = root.getConfigurationSection(id);
                if (section == null || !id.matches("[a-z0-9_/-]+")) {
                    throw new IllegalArgumentException("Invalid station definition");
                }
                Material material = Material.matchMaterial(section.getString("material", ""));
                if (material == null || !material.isBlock() || !material.isItem() || material.hasGravity()) {
                    throw new IllegalArgumentException("Station material must be a placeable, non-falling block item");
                }
                String modelKey = section.getString("model");
                NamespacedKey model = modelKey == null ? null : NamespacedKey.fromString(modelKey);
                if (modelKey != null && model == null) {
                    throw new IllegalArgumentException("Invalid model key");
                }
                next.put(id, new StationType(id, section.getString("name", id), material,
                        new StationLayout(section.getInt("ingredient-slots")), model));
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("조리 도구 설정 오류 (" + id + "): " + ex.getMessage());
            }
        }
        types.clear();
        types.putAll(next);
        for (var stations : List.copyOf(loaded.values())) {
            if (!stations.isEmpty()) {
                Chunk chunk = stations.values().iterator().next().block.getChunk();
                unload(chunk);
                load(chunk);
            }
        }
    }

    public Set<String> stationIds() {
        return Set.copyOf(types.keySet());
    }

    Station get(Block block) {
        var stations = loaded.get(ChunkKey.of(block));
        return stations == null ? null : stations.get(block);
    }

    StationType type(String id) {
        return types.get(id);
    }

    String tokenType(ItemStack item) {
        return empty(item) ? null : item.getPersistentDataContainer().get(itemKey, PersistentDataType.STRING);
    }

    ItemStack token(StationType type) {
        var item = StationItems.named(type.material(), type.name(), NamedTextColor.GOLD, type.model());
        item.editPersistentDataContainer(data -> data.set(itemKey, PersistentDataType.STRING, type.id()));
        return item;
    }

    void load(Chunk chunk) {
        ChunkKey key = ChunkKey.of(chunk);
        if (loaded.containsKey(key)) {
            return;
        }
        storage.load(chunk, types, station -> {
            index(station);
            if (station.type.model() != null) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (get(station.block) == station) {
                        showDisplay(station);
                    }
                });
            }
        });
    }

    void unload(Chunk chunk) {
        var stations = loaded.remove(ChunkKey.of(chunk));
        if (stations != null) {
            for (Station station : stations.values()) {
                if (dirty.remove(station)) {
                    storage.write(station);
                }
                station.detach();
            }
        }
    }

    void place(Block block, StationType type) {
        if (get(block) != null) {
            discard(block);
        }
        Station station = new Station(block, type);
        storage.write(station);
        index(station);
        showDisplay(station);
    }

    void discard(Block block) {
        var stations = loaded.get(ChunkKey.of(block));
        Station station = stations == null ? null : stations.remove(block);
        if (station != null) {
            dirty.remove(station);
            station.detach();
            if (stations.isEmpty()) {
                loaded.remove(ChunkKey.of(block));
            }
        }
        storage.remove(block);
    }

    private void index(Station station) {
        loaded.computeIfAbsent(ChunkKey.of(station.block), ignored -> new HashMap<>())
                .put(station.block, station);
    }

    private void showDisplay(Station station) {
        if (station.type.model() != null) {
            station.display = station.block.getWorld().spawn(
                    station.block.getLocation().add(0.5, 0.65, 0.5), ItemDisplay.class, display -> {
                        display.setPersistent(false);
                        display.setItemStack(StationItems.named(station.type.material(), station.type.name(),
                                NamedTextColor.GOLD, station.type.model()));
                    });
        }
    }

    void changed(Station station) {
        dirty.remove(station);
        storage.write(station);
        if (!station.inventory.getViewers().isEmpty()) {
            refresh(station, System.currentTimeMillis());
        }
    }

    void afterVanillaChange(Station station) {
        dirty.add(station);
        if (saveTask == null) {
            saveTask = Bukkit.getScheduler().runTask(plugin, this::flush);
        }
    }

    private void flush() {
        saveTask = null;
        for (Station station : List.copyOf(dirty)) {
            changed(station);
        }
    }

    void start(Station station, UUID cooker, long now) {
        if (station.batch != null || station.starting || !empty(station.output())) {
            return;
        }
        ItemStack[] original = station.ingredients();
        List<ItemStack> ingredients = Arrays.stream(original)
                .map(item -> empty(item) ? null : item.clone()).toList();
        Optional<CookPlan> preview = plugin.kitchen().plan(station.type.id(), ingredients);
        if (preview.isEmpty() || (cooker == null && preview.get().failed())) {
            return;
        }
        station.starting = true;
        try {
            CookStartEvent event = new CookStartEvent(station.block, station.type.id(), preview.get(), cooker);
            Bukkit.getPluginManager().callEvent(event);
            if (event.isCancelled() || get(station.block) != station
                    || !Arrays.equals(original, station.ingredients())) {
                return;
            }
            var outcome = plugin.kitchen().cook(station.type.id(), ingredients, cooker, station.block);
            if (get(station.block) != station) {
                return;
            }
            if (empty(outcome.result())) {
                throw new IllegalStateException("Kitchen returned an empty result");
            }
            station.batch = CookBatch.start(outcome.result().clone(), outcome.recipe(), outcome.grade(),
                    cooker, now, outcome.cookSeconds());
            for (int i = 0; i < station.type.layout().ingredients(); i++) {
                station.inventory.setItem(i, null);
            }
            finish(station, now);
            changed(station);
        } finally {
            station.starting = false;
        }
    }

    void collected(Station station, Player taker) {
        var batch = station.batch;
        boolean finished = batch != null && empty(station.output());
        if (finished) {
            station.batch = null;
        }
        changed(station);
        if (finished) {
            Bukkit.getPluginManager().callEvent(new CookCollectEvent(station.block, batch.recipe(),
                    batch.result(), batch.grade(), batch.cookerId(), taker));
        }
    }

    private boolean finish(Station station, long now) {
        if (!station.cooking() || !station.batch.ready(now)) {
            return false;
        }
        station.inventory.setItem(station.type.layout().output(), station.batch.result().clone());
        return true;
    }

    void open(Station station, Player player) {
        long now = System.currentTimeMillis();
        if (finish(station, now)) {
            changed(station);
        }
        refresh(station, now);
        player.openInventory(station.inventory);
    }

    private void refresh(Station station, long now) {
        ItemStack button;
        if (station.cooking()) {
            button = button(Material.CLOCK, "조리 중 · " + station.batch.remainingSeconds(now) + "초 남음",
                    NamedTextColor.GOLD);
        } else if (!empty(station.output())) {
            button = button(Material.CHEST, "완성된 요리를 꺼내세요", NamedTextColor.GREEN);
        } else {
            Optional<CookPlan> preview = plugin.kitchen().plan(station.type.id(), Arrays.asList(station.ingredients()));
            button = preview.map(plan -> button(plan.failed() ? Material.RED_DYE : Material.LIME_DYE,
                    (plan.failed() ? "실패작 경고 · " : "") + plan.displayName() + " · " + plan.cookSeconds() + "초",
                    plan.failed() ? NamedTextColor.RED : NamedTextColor.GREEN))
                    .orElseGet(() -> button(Material.GRAY_DYE, "재료를 넣으세요", NamedTextColor.GRAY));
        }
        int slot = station.type.layout().button();
        if (!button.equals(station.inventory.getItem(slot))) {
            station.inventory.setItem(slot, button);
        }
    }

    private ItemStack button(Material material, String title, NamedTextColor color) {
        return StationItems.named(material, title, color, null);
    }

    private List<Station> snapshot() {
        return loaded.values().stream().flatMap(map -> map.values().stream()).toList();
    }

    private void tickViewers() {
        long now = System.currentTimeMillis();
        for (Station station : snapshot()) {
            if (station.cooking() && !station.inventory.getViewers().isEmpty()) {
                refresh(station, now);
            }
        }
    }

    private void tickHoppers() {
        long now = System.currentTimeMillis();
        Set<Block> usedHoppers = new HashSet<>();
        for (Station station : snapshot()) {
            if (get(station.block) != station) {
                continue;
            }
            if (station.block.getType() != station.type.material()) {
                discard(station.block);
                continue;
            }
            if (finish(station, now)) {
                changed(station);
            }
            if (!empty(station.output())) {
                pull(station, usedHoppers);
            }
            if (get(station.block) == station && station.batch == null && feed(station, usedHoppers)) {
                start(station, null, now);
            }
        }
    }

    private void pull(Station station, Set<Block> used) {
        Block block = station.block.getRelative(BlockFace.DOWN);
        Hopper hopper = hopper(block, null, used);
        if (hopper == null) {
            return;
        }
        ItemStack output = station.output();
        Inventory target = hopper.getInventory();
        if (StationItems.insert(target, target.getSize(), output.asQuantity(1)) == 0) {
            station.inventory.setItem(station.type.layout().output(), StationItems.amount(output, output.getAmount() - 1));
            used.add(block);
            collected(station, null);
        }
    }

    private boolean feed(Station station, Set<Block> used) {
        for (BlockFace face : INLETS) {
            Block block = station.block.getRelative(face);
            Hopper hopper = hopper(block, face.getOppositeFace(), used);
            if (hopper == null) {
                continue;
            }
            Inventory source = hopper.getInventory();
            for (int i = 0; i < source.getSize(); i++) {
                ItemStack stack = source.getItem(i);
                if (!empty(stack) && StationItems.insert(station.inventory,
                        station.type.layout().ingredients(), stack.asQuantity(1)) == 0) {
                    source.setItem(i, StationItems.amount(stack, stack.getAmount() - 1));
                    used.add(block);
                    changed(station);
                    return true;
                }
            }
        }
        return false;
    }

    private Hopper hopper(Block block, BlockFace direction, Set<Block> used) {
        if (used.contains(block) || block.getY() < block.getWorld().getMinHeight()
                || block.getY() >= block.getWorld().getMaxHeight()
                || !block.getWorld().isChunkLoaded(block.getX() >> 4, block.getZ() >> 4)
                || block.getType() != Material.HOPPER
                || !(block.getBlockData() instanceof org.bukkit.block.data.type.Hopper data)
                || !data.isEnabled() || (direction != null && data.getFacing() != direction)) {
            return null;
        }
        return (Hopper) block.getState(false);
    }

    private record ChunkKey(UUID world, long position) {
        static ChunkKey of(Chunk chunk) {
            return new ChunkKey(chunk.getWorld().getUID(), chunk.getChunkKey());
        }

        static ChunkKey of(Block block) {
            return new ChunkKey(block.getWorld().getUID(), Chunk.getChunkKey(block.getX() >> 4, block.getZ() >> 4));
        }
    }

    private final class GiveCommand implements CookCommand.Subcommand {
        @Override
        public String permission() {
            return CookCommand.ADMIN;
        }

        @Override
        public String usage() {
            return "/cook station <조리 도구 ID> [수량]";
        }

        @Override
        public void execute(CommandSender sender, String[] args) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("플레이어만 조리 도구를 받을 수 있습니다.", NamedTextColor.RED));
                return;
            }
            if (args.length < 1 || args.length > 2 || !types.containsKey(args[0])) {
                sender.sendMessage(Component.text(usage(), NamedTextColor.YELLOW));
                return;
            }
            ItemStack item = token(types.get(args[0]));
            try {
                int amount = args.length == 2 ? Integer.parseInt(args[1]) : 1;
                if (amount < 1 || amount > item.getMaxStackSize()) {
                    throw new NumberFormatException();
                }
                var overflow = player.getInventory().addItem(item.asQuantity(amount));
                overflow.values().forEach(stack -> player.getWorld().dropItemNaturally(player.getLocation(), stack));
            } catch (NumberFormatException ex) {
                sender.sendMessage(Component.text("수량은 1~" + item.getMaxStackSize() + " 사이여야 합니다.",
                        NamedTextColor.RED));
            }
        }

        @Override
        public Collection<String> suggest(CommandSender sender, String[] args) {
            return args.length == 1
                    ? types.keySet().stream().filter(id -> id.startsWith(args[0])).sorted().toList()
                    : List.of();
        }
    }
}
