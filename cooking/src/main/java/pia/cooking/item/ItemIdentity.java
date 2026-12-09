package pia.cooking.item;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

/**
 * 서버 공통 아이템 포맷을 읽고 쓰는 유일한 클래스. [공용 계약]
 * <p>
 * 아이템 식별 방식이 팀 합의로 바뀌면(ItemsAdder, Nexo 등) 이 클래스만 고친다.
 * <ul>
 *   <li>{@code <namespace>:item_id} (STRING) — 예: farm:tomato, food:tomato_soup</li>
 *   <li>{@code <namespace>:grade} (INTEGER) — 1~5, 없으면 1</li>
 * </ul>
 * PDC 에 ID 가 없는 바닐라 아이템은 {@code minecraft:carrot} 같은 바닐라 키로 취급한다.
 */
public final class ItemIdentity {

    public static final String VANILLA_PREFIX = "minecraft:";
    public static final int MIN_GRADE = 1;
    public static final int MAX_GRADE = 5;

    private final NamespacedKey idKey;
    private final NamespacedKey gradeKey;

    public ItemIdentity(String namespace) {
        this.idKey = new NamespacedKey(namespace, "item_id");
        this.gradeKey = new NamespacedKey(namespace, "grade");
    }

    /** 아이템 ID. null 이나 빈 아이템이면 null. */
    public String idOf(ItemStack item) {
        if (item == null || item.isEmpty()) {
            return null;
        }
        String id = item.getPersistentDataContainer().get(idKey, PersistentDataType.STRING);
        return id != null ? id : VANILLA_PREFIX + item.getType().getKey().getKey();
    }

    /** 등급 1~5. 등급이 없는 아이템은 1. */
    public int gradeOf(ItemStack item) {
        if (item == null || item.isEmpty()) {
            return MIN_GRADE;
        }
        Integer grade = item.getPersistentDataContainer().get(gradeKey, PersistentDataType.INTEGER);
        return grade == null ? MIN_GRADE : clampGrade(grade);
    }

    public void stamp(ItemMeta meta, String id, int grade) {
        meta.getPersistentDataContainer().set(idKey, PersistentDataType.STRING, id);
        meta.getPersistentDataContainer().set(gradeKey, PersistentDataType.INTEGER, clampGrade(grade));
    }

    public static int clampGrade(int grade) {
        return Math.max(MIN_GRADE, Math.min(MAX_GRADE, grade));
    }
}
