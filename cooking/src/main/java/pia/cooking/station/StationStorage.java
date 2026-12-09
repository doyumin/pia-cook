package pia.cooking.station;

import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import pia.cooking.kitchen.Recipe;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static org.bukkit.persistence.PersistentDataType.*;

final class StationStorage {
    private final Plugin plugin;
    private static final String PREFIX = "station/";

    StationStorage(Plugin plugin) {
        this.plugin = plugin;
    }

    void write(Station station) {
        PersistentDataContainer chunk = station.block.getChunk().getPersistentDataContainer();
        Data data = child(chunk);
        StationType type = station.type;
        data.put("id", STRING, type.id());
        data.put("name", STRING, type.name());
        data.put("material", STRING, type.material().name());
        data.put("slots", INTEGER, type.layout().ingredients());
        if (type.model() != null) {
            data.put("model", STRING, type.model().toString());
        }
        data.put("ingredients", BYTE_ARRAY, ItemStack.serializeItemsAsBytes(station.ingredients()));
        if (!Station.empty(station.output())) {
            data.put("output", BYTE_ARRAY, station.output().serializeAsBytes());
        }
        var batch = station.batch;
        if (batch != null) {
            data.put("result", BYTE_ARRAY, batch.result().serializeAsBytes());
            data.put("started_at", LONG, batch.startedAt());
            data.put("duration", INTEGER, batch.seconds());
            data.put("grade", INTEGER, batch.grade());
            if (batch.cookerId() != null) {
                data.put("cooker", STRING, batch.cookerId().toString());
            }
            if (batch.recipe() != null) {
                data.put("recipe", TAG_CONTAINER, writeRecipe(data.container(), batch.recipe()).container());
            }
        }
        chunk.set(locationKey(station.block), TAG_CONTAINER, data.container());
    }

    void remove(Block block) {
        var data = block.getChunk().getPersistentDataContainer();
        var key = locationKey(block);
        if (data.has(key)) {
            data.remove(key);
        }
    }

    void load(Chunk chunk, Map<String, StationType> types, Consumer<Station> add) {
        var container = chunk.getPersistentDataContainer();
        for (NamespacedKey key : container.getKeys()) {
            if (!key.getNamespace().equals(key("id").getNamespace()) || !key.getKey().startsWith(PREFIX)) {
                continue;
            }
            try {
                String[] position = key.getKey().substring(PREFIX.length()).split("/");
                Block block = chunk.getBlock(Integer.parseInt(position[0]), Integer.parseInt(position[1]),
                        Integer.parseInt(position[2]));
                var data = new Data(container.get(key, TAG_CONTAINER));
                Station station = read(block, data, types);
                if (station == null) {
                    container.remove(key);
                } else {
                    add.accept(station);
                }
            } catch (RuntimeException ex) {
                plugin.getLogger().warning("조리 도구 데이터를 읽을 수 없습니다 (" + key + "): " + ex.getMessage());
            }
        }
    }

    private Station read(Block block, Data data, Map<String, StationType> types) {
        Material material = Material.valueOf(data.require("material", STRING));
        if (block.getType() != material) {
            return null;
        }
        String id = data.require("id", STRING);
        StationType configured = types.get(id);
        String name = configured == null ? data.require("name", STRING) : configured.name();
        String storedModel = data.get("model", STRING);
        NamespacedKey model = configured == null
                ? (storedModel == null ? null : NamespacedKey.fromString(storedModel)) : configured.model();
        StationLayout layout = new StationLayout(data.require("slots", INTEGER));
        Station station = new Station(block, new StationType(id, name, material, layout, model));
        ItemStack[] ingredients = ItemStack.deserializeItemsFromBytes(data.require("ingredients", BYTE_ARRAY));
        if (ingredients.length != layout.ingredients()) {
            throw new IllegalArgumentException("Unexpected ingredient slot count");
        }
        for (int i = 0; i < ingredients.length; i++) {
            station.inventory.setItem(i, ingredients[i]);
        }
        byte[] result = data.get("result", BYTE_ARRAY);
        if (result != null) {
            String cooker = data.get("cooker", STRING);
            PersistentDataContainer recipe = data.get("recipe", TAG_CONTAINER);
            station.batch = new CookBatch<>(ItemStack.deserializeBytes(result),
                    recipe == null ? null : readRecipe(new Data(recipe)),
                    data.require("grade", INTEGER), cooker == null ? null : UUID.fromString(cooker),
                    data.require("started_at", LONG), data.require("duration", INTEGER));
            byte[] output = data.get("output", BYTE_ARRAY);
            if (output != null) {
                station.inventory.setItem(layout.output(), ItemStack.deserializeBytes(output));
            }
        }
        return station;
    }

    private Data writeRecipe(PersistentDataContainer parent, Recipe recipe) {
        Data data = child(parent);
        data.put("id", STRING, recipe.id());
        data.put("name", STRING, recipe.name());
        data.put("station", STRING, recipe.station());
        List<String> ingredients = List.copyOf(recipe.ingredients().keySet());
        data.put("ingredients", LIST.strings(), ingredients);
        data.put("amounts", INTEGER_ARRAY, ingredients.stream().mapToInt(recipe.ingredients()::get).toArray());
        if (recipe.mainIngredient() != null) {
            data.put("main_ingredient", STRING, recipe.mainIngredient());
        }
        data.put("result_id", STRING, recipe.resultId());
        data.put("result_amount", INTEGER, recipe.resultAmount());
        data.put("seconds", INTEGER, recipe.cookSeconds());
        data.put("mastery_exp", INTEGER, recipe.masteryExp());
        data.put("island_exp", INTEGER, recipe.islandExp());
        return data;
    }

    private Recipe readRecipe(Data data) {
        List<String> ingredients = data.require("ingredients", LIST.strings());
        int[] amounts = data.require("amounts", INTEGER_ARRAY);
        if (ingredients.size() != amounts.length) {
            throw new IllegalArgumentException("Unexpected recipe ingredient count");
        }
        Map<String, Integer> quantities = new LinkedHashMap<>();
        for (int i = 0; i < ingredients.size(); i++) {
            quantities.put(ingredients.get(i), amounts[i]);
        }
        return new Recipe(data.require("id", STRING), data.require("name", STRING),
                data.require("station", STRING), quantities, data.get("main_ingredient", STRING),
                data.require("result_id", STRING), data.require("result_amount", INTEGER),
                data.require("seconds", INTEGER), data.require("mastery_exp", INTEGER),
                data.require("island_exp", INTEGER));
    }

    private NamespacedKey locationKey(Block block) {
        return key(PREFIX + (block.getX() & 15) + "/" + block.getY() + "/" + (block.getZ() & 15));
    }

    private NamespacedKey key(String name) {
        return new NamespacedKey(plugin, name);
    }

    private Data child(PersistentDataContainer parent) {
        return new Data(parent.getAdapterContext().newPersistentDataContainer());
    }

    private record Data(PersistentDataContainer container) {
        private static NamespacedKey field(String name) {
            return new NamespacedKey("cooking", name);
        }

        <T> void put(String name, PersistentDataType<?, T> type, T value) {
            container.set(field(name), type, value);
        }

        <T> T get(String name, PersistentDataType<?, T> type) {
            return container.get(field(name), type);
        }

        <T> T require(String name, PersistentDataType<?, T> type) {
            T value = get(name, type);
            if (value == null) {
                throw new IllegalArgumentException("Missing station field " + name);
            }
            return value;
        }
    }
}
