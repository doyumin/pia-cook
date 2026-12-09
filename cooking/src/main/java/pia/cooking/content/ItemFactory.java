package pia.cooking.content;

import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Consumable;
import io.papermc.paper.datacomponent.item.FoodProperties;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import pia.cooking.item.ItemIdentity;

import java.util.List;
import java.util.function.Supplier;

/**
 * 커스텀 아이템(재료·요리) 생성. 아이템 ID·등급은 반드시 {@link ItemIdentity} 로만 기록한다.
 * 같은 ID + 같은 등급이면 완전히 같은 아이템이 만들어져서 쌓인다 (UUID 등 임의 값을 넣지 않는다).
 */
public final class ItemFactory {

    private static final TextColor[] GRADE_COLORS = {
            NamedTextColor.WHITE, NamedTextColor.GREEN, NamedTextColor.AQUA,
            NamedTextColor.LIGHT_PURPLE, NamedTextColor.GOLD
    };

    private final Supplier<ItemIdentity> identity;

    public ItemFactory(Supplier<ItemIdentity> identity) {
        this.identity = identity;
    }

    public static TextColor gradeColor(int grade) {
        return GRADE_COLORS[Grade.clamp(grade) - Grade.MIN];
    }

    public static Component gradeLine(int grade) {
        return Component.text(Grade.stars(grade) + " " + Grade.name(grade), gradeColor(grade))
                .decoration(TextDecoration.ITALIC, false);
    }

    /** 등급이 반영된 실제 아이템. */
    public ItemStack create(ItemDef def, int grade, int amount) {
        int g = Grade.clamp(grade);
        ItemStack stack = def.type().createItemStack(Math.max(1, amount));
        int vanillaMax = def.type().getMaxStackSize();
        stack.editMeta(meta -> {
            meta.displayName(Component.text(def.name(), gradeColor(g)).decoration(TextDecoration.ITALIC, false));
            meta.lore(List.of(gradeLine(g)));
            if (def.model() != null) {
                meta.setItemModel(def.model());
            }
            if (vanillaMax < 64) {
                // 수프류는 기본 1개까지만 쌓여서 같은 ID·등급끼리 쌓이지 않는다
                meta.setMaxStackSize(64);
            }
            identity.get().stamp(meta, def.id(), g);
        });
        if (def.edible()) {
            ItemDef.Eating eating = def.eating();
            stack.setData(DataComponentTypes.FOOD, FoodProperties.food()
                    .nutrition(eating.nutrition())
                    .saturation(eating.saturation())
                    .canAlwaysEat(eating.alwaysEdible()));
            // 재료 아이템 원본(썩은 살점 등)의 기본 효과는 쓰지 않고, 버프는 ContentModule 의 섭취 이벤트가 준다
            stack.setData(DataComponentTypes.CONSUMABLE, Consumable.consumable());
            stack.unsetData(DataComponentTypes.USE_REMAINDER);
        }
        return stack;
    }

    /** 레시피북 등에 보여줄 장식용 아이템. ID·등급 정보가 없어서 진짜 아이템으로 오인되지 않는다. */
    public ItemStack display(ItemType type, NamespacedKey model, int amount, Component name, List<Component> lore) {
        ItemStack stack = type.createItemStack(Math.max(1, amount));
        stack.editMeta(meta -> {
            meta.displayName(name.decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            if (model != null) {
                meta.setItemModel(model);
            }
        });
        return stack;
    }
}
