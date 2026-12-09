package pia.cooking.content;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemType;
import org.bukkit.plugin.Plugin;
import org.bukkit.potion.PotionEffectType;
import pia.cooking.kitchen.Recipe;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

/** content.yml / items.yml / recipes.yml 을 읽어 {@link ContentData} 한 벌을 만든다. */
final class ContentLoader {

    static final List<String> FILES = List.of("content.yml", "items.yml", "recipes.yml");

    private final Plugin plugin;
    private final Consumer<String> warn;
    private final Consumer<String> info;

    ContentLoader(Plugin plugin) {
        this.plugin = plugin;
        this.warn = message -> plugin.getLogger().warning(message);
        this.info = message -> plugin.getLogger().info(message);
    }

    /** 데이터 폴더에 파일이 없을 때만 기본 파일을 복사한다. */
    void saveDefaults() {
        for (String name : FILES) {
            if (!new File(plugin.getDataFolder(), name).exists()) {
                plugin.saveResource(name, false);
            }
        }
    }

    /**
     * 모든 파일을 새로 읽는다. YAML 문법 오류면 예외를 던진다 (호출자가 이전 데이터를 유지한다).
     * 개별 항목의 오류는 경고만 남기고 그 항목만 건너뛴다.
     */
    ContentData load(Set<String> stationIds) throws IOException, InvalidConfigurationException {
        ContentConfig config = loadConfig(read("content.yml"));
        ItemCatalog catalog = loadItems(read("items.yml"));
        RecipeBook recipes = loadRecipes(read("recipes.yml"), catalog, stationIds);
        GradeCalculator grades = new GradeCalculator(config.grade(), ContentData::roll);
        return new ContentData(config, catalog, recipes, grades);
    }

    private YamlConfiguration read(String name) throws IOException, InvalidConfigurationException {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.load(new File(plugin.getDataFolder(), name));
        return yaml;
    }

    // ---- content.yml ----

    private ContentConfig loadConfig(YamlConfiguration yaml) {
        GradeSettings defaults = GradeSettings.DEFAULT;
        GradeSettings grade = new GradeSettings(
                yaml.getDouble("grade.main-ingredient-weight", defaults.mainIngredientWeight()),
                yaml.getDouble("grade.upgrade-chance", defaults.upgradeChance()),
                yaml.getDouble("grade.great-success-chance", defaults.greatSuccessChance()));
        int failSeconds = Math.max(1, yaml.getInt("fail.cook-seconds", 8));
        double perGrade = Math.max(0, yaml.getDouble("eating.duration-bonus-per-grade", 0.25));

        Map<String, ContentConfig.StationInfo> stations = new LinkedHashMap<>();
        ConfigurationSection section = yaml.getConfigurationSection("stations");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection entry = section.getConfigurationSection(id);
                if (entry == null) {
                    warn.accept("content.yml: stations." + id + " 은(는) 설정 묶음이어야 합니다.");
                    continue;
                }
                ItemType icon = ItemCatalog.parseType(entry.getString("icon", "barrel"));
                if (icon == null) {
                    warn.accept("content.yml: stations." + id + ".icon 아이템을 찾을 수 없어 통(barrel)으로 대체합니다.");
                    icon = ItemType.BARREL;
                }
                stations.put(id, new ContentConfig.StationInfo(entry.getString("name", id), icon));
            }
        }
        return new ContentConfig(grade, failSeconds, perGrade, stations);
    }

    // ---- items.yml ----

    private ItemCatalog loadItems(YamlConfiguration yaml) {
        Map<String, ItemDef> defs = new LinkedHashMap<>();
        ConfigurationSection section = yaml.getConfigurationSection("items");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection entry = section.getConfigurationSection(id);
                if (entry == null) {
                    warn.accept("items.yml: '" + id + "' 은(는) 설정 묶음이어야 합니다. 건너뜁니다.");
                    continue;
                }
                ItemDef def = parseItem(id, entry);
                if (def != null) {
                    defs.put(id, def);
                }
            }
        }
        if (!defs.containsKey(ItemCatalog.FAILED_DISH_ID)) {
            warn.accept("items.yml: '" + ItemCatalog.FAILED_DISH_ID + "' 이(가) 없어 내장 기본 실패작을 사용합니다.");
        }
        return new ItemCatalog(defs);
    }

    private ItemDef parseItem(String id, ConfigurationSection entry) {
        if (!id.matches("[a-z0-9_]+:[a-z0-9_/]+") || id.startsWith("minecraft:")) {
            warn.accept("items.yml: 아이템 ID '" + id + "' 이(가) 올바르지 않습니다 (예: farm:tomato, minecraft: 는 예약됨). 건너뜁니다.");
            return null;
        }
        ItemType type = ItemCatalog.parseType(entry.getString("material"));
        if (type == null) {
            warn.accept("items.yml: '" + id + "' 의 material '" + entry.getString("material") + "' 을(를) 찾을 수 없습니다. 건너뜁니다.");
            return null;
        }
        String name = entry.getString("name");
        if (name == null || name.isBlank()) {
            warn.accept("items.yml: '" + id + "' 에 name 이 없습니다. 건너뜁니다.");
            return null;
        }
        NamespacedKey model = null;
        String modelText = entry.getString("model");
        if (modelText != null && !modelText.isBlank()) {
            model = NamespacedKey.fromString(modelText.trim().toLowerCase(Locale.ROOT));
            if (model == null) {
                warn.accept("items.yml: '" + id + "' 의 model '" + modelText + "' 형식이 올바르지 않아 무시합니다.");
            }
        }
        ItemDef.Eating eating = null;
        ConfigurationSection eat = entry.getConfigurationSection("eating");
        if (eat != null) {
            eating = new ItemDef.Eating(
                    Math.max(0, eat.getInt("nutrition", 4)),
                    (float) Math.max(0, eat.getDouble("saturation", 4.0)),
                    eat.getBoolean("always-edible", true),
                    parseEffects(id, eat.getMapList("effects")));
        }
        return new ItemDef(id, type, name, model, eating);
    }

    private List<ItemDef.Effect> parseEffects(String itemId, List<Map<?, ?>> raw) {
        List<ItemDef.Effect> effects = new ArrayList<>();
        for (Map<?, ?> map : raw) {
            String key = String.valueOf(map.get("effect")).toLowerCase(Locale.ROOT);
            NamespacedKey nsKey = NamespacedKey.fromString(key.contains(":") ? key : "minecraft:" + key);
            PotionEffectType type = nsKey == null ? null : Registry.EFFECT.get(nsKey);
            if (type == null) {
                warn.accept("items.yml: '" + itemId + "' 의 효과 '" + map.get("effect") + "' 을(를) 찾을 수 없어 무시합니다.");
                continue;
            }
            int amplifier = intOf(map.get("amplifier"), 0);
            int seconds = intOf(map.get("seconds"), 0);
            if (amplifier < 0 || seconds < 1) {
                warn.accept("items.yml: '" + itemId + "' 의 효과 '" + key + "' 은(는) amplifier>=0, seconds>=1 이어야 합니다. 무시합니다.");
                continue;
            }
            effects.add(new ItemDef.Effect(type, amplifier, seconds));
        }
        return effects;
    }

    // ---- recipes.yml ----

    private RecipeBook loadRecipes(YamlConfiguration yaml, ItemCatalog catalog, Set<String> stationIds) {
        if (stationIds.isEmpty()) {
            info.accept("등록된 조리 도구가 없어 레시피의 조리 도구 ID 검증을 건너뜁니다.");
        }
        List<Recipe> candidates = new ArrayList<>();
        ConfigurationSection section = yaml.getConfigurationSection("recipes");
        if (section != null) {
            for (String id : section.getKeys(false)) {
                ConfigurationSection entry = section.getConfigurationSection(id);
                if (entry == null) {
                    warn.accept("recipes.yml: '" + id + "' 은(는) 설정 묶음이어야 합니다. 건너뜁니다.");
                    continue;
                }
                Recipe recipe = parseRecipe(id, entry);
                if (recipe != null) {
                    candidates.add(recipe);
                }
            }
        }
        RecipeBook book = RecipeBook.build(candidates, stationIds, catalog::isKnown, catalog::isCustom, warn);
        info.accept("레시피 " + book.all().size() + "개, 커스텀 아이템 " + catalog.ids().size() + "종을 불러왔습니다.");
        return book;
    }

    private Recipe parseRecipe(String id, ConfigurationSection entry) {
        ConfigurationSection ingredientSection = entry.getConfigurationSection("ingredients");
        if (ingredientSection == null) {
            warn.accept("recipes.yml: '" + id + "' 에 ingredients 가 없습니다. 건너뜁니다.");
            return null;
        }
        // 순서를 유지하는 맵으로 읽어서 주재료 기본값(개수가 가장 많은 재료, 동률이면 먼저 적힌 것)을 정한다
        Map<String, Integer> ingredients = new LinkedHashMap<>();
        for (String ingredientId : ingredientSection.getKeys(false)) {
            Object value = ingredientSection.get(ingredientId);
            if (!(value instanceof Number number)) {
                warn.accept("recipes.yml: '" + id + "' 의 재료 '" + ingredientId + "' 개수가 숫자가 아닙니다. 건너뜁니다.");
                return null;
            }
            ingredients.put(ingredientId, number.intValue());
        }
        if (ingredients.isEmpty()) {
            warn.accept("recipes.yml: '" + id + "' 의 재료가 비어 있습니다. 건너뜁니다.");
            return null;
        }
        String main = entry.getString("main-ingredient");
        if (main == null || main.isBlank()) {
            main = RecipeBook.defaultMainIngredient(ingredients);
        }
        return new Recipe(
                id,
                entry.getString("name", id),
                entry.getString("station", ""),
                ingredients,
                main,
                entry.getString("result.item", ""),
                entry.getInt("result.amount", 1),
                entry.getInt("cook-seconds", 10),
                entry.getInt("mastery-exp", 0),
                entry.getInt("island-exp", 0));
    }

    private static int intOf(Object value, int fallback) {
        return value instanceof Number number ? number.intValue() : fallback;
    }
}
