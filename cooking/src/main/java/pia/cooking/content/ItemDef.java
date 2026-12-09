package pia.cooking.content;

import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemType;
import org.bukkit.potion.PotionEffectType;

import java.util.List;

/**
 * items.yml 의 아이템 한 종류.
 *
 * @param model  리소스팩 아이템 모델 (없으면 null → 바닐라 외형)
 * @param eating 먹을 수 있는 아이템이면 먹는 방식, 아니면 null
 */
public record ItemDef(String id, ItemType type, String name, NamespacedKey model, Eating eating) {

    /** 먹었을 때의 영양과 버프. */
    public record Eating(int nutrition, float saturation, boolean alwaysEdible, List<Effect> effects) {
        public Eating {
            effects = List.copyOf(effects);
        }
    }

    /** 기본 지속시간(초) 은 1등급 기준이다. 등급이 높으면 길어진다. */
    public record Effect(PotionEffectType type, int amplifier, int seconds) {
    }

    public boolean edible() {
        return eating != null;
    }
}
