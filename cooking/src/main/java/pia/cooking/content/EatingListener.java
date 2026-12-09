package pia.cooking.content;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import pia.cooking.item.ItemIdentity;

import java.util.function.Supplier;

/**
 * 요리를 먹으면 items.yml 에 적힌 버프를 준다.
 * 지속시간 = 기본 초 × 20 × (1 + 등급당 증가율 × (등급 - 1)). 증가율은 content.yml 의 eating.duration-bonus-per-grade.
 */
final class EatingListener implements Listener {

    private final Supplier<ItemIdentity> identity;
    private final Supplier<ContentData> data;

    EatingListener(Supplier<ItemIdentity> identity, Supplier<ContentData> data) {
        this.identity = identity;
        this.data = data;
    }

    // 다른 플러그인이 취소했다면 효과를 주지 않도록 마지막에 처리한다
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent event) {
        ItemStack item = event.getItem();
        ItemIdentity ids = identity.get();
        String id = ids.idOf(item);
        if (id == null) {
            return;
        }
        ContentData snapshot = data.get();
        ItemDef def = snapshot.items().get(id);
        if (def == null || !def.edible()) {
            return;
        }
        int grade = ids.gradeOf(item);
        double perGrade = snapshot.config().eatingDurationBonusPerGrade();
        Player player = event.getPlayer();
        for (ItemDef.Effect effect : def.eating().effects()) {
            int ticks = Grade.scaledDurationTicks(effect.seconds(), grade, perGrade);
            player.addPotionEffect(new PotionEffect(effect.type(), ticks, effect.amplifier()));
        }
    }
}
