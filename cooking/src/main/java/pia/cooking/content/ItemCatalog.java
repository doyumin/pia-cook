package pia.cooking.content;

import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.inventory.ItemType;
import pia.cooking.item.ItemIdentity;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** items.yml 에 정의된 커스텀 아이템 목록. 바닐라 아이템은 {@code minecraft:<key>} 로 바로 쓴다. */
public final class ItemCatalog {

    /** 조리에 실패했을 때 나오는 아이템 ID. items.yml 에 없으면 내장 기본값을 쓴다. */
    public static final String FAILED_DISH_ID = "food:failed_dish";

    private final Map<String, ItemDef> defs;

    ItemCatalog(Map<String, ItemDef> defs) {
        Map<String, ItemDef> all = new LinkedHashMap<>(defs);
        all.computeIfAbsent(FAILED_DISH_ID, k -> builtinFailedDish());
        this.defs = Collections.unmodifiableMap(all);
    }

    public static ItemCatalog empty() {
        return new ItemCatalog(Map.of());
    }

    private static ItemDef builtinFailedDish() {
        ItemDef.Effect nausea = new ItemDef.Effect(org.bukkit.potion.PotionEffectType.NAUSEA, 0, 8);
        return new ItemDef(FAILED_DISH_ID, ItemType.ROTTEN_FLESH, "정체불명의 요리", null,
                new ItemDef.Eating(2, 0.5f, true, List.of(nausea)));
    }

    public ItemDef get(String id) {
        return defs.get(id);
    }

    public ItemDef failedDish() {
        return defs.get(FAILED_DISH_ID);
    }

    public Set<String> ids() {
        return defs.keySet();
    }

    public boolean isCustom(String id) {
        return defs.containsKey(id);
    }

    /** 재료로 쓸 수 있는 ID 인가: 커스텀 아이템이거나 실제로 있는 바닐라 아이템. */
    public boolean isKnown(String id) {
        return defs.containsKey(id) || vanillaType(id) != null;
    }

    /** {@code minecraft:carrot} 형태의 ID → ItemType. 아니면 null. */
    public static ItemType vanillaType(String id) {
        if (id == null || !id.startsWith(ItemIdentity.VANILLA_PREFIX)) {
            return null;
        }
        NamespacedKey key = NamespacedKey.fromString(id);
        return key == null ? null : Registry.ITEM.get(key);
    }

    /** "CAULDRON", "cauldron", "minecraft:cauldron" 모두 허용. 못 찾으면 null. */
    public static ItemType parseType(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String lower = text.trim().toLowerCase(Locale.ROOT);
        NamespacedKey key = NamespacedKey.fromString(lower.contains(":") ? lower : "minecraft:" + lower);
        return key == null ? null : Registry.ITEM.get(key);
    }
}
