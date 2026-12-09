package pia.cooking.content;

import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import pia.cooking.CookingPlugin;
import pia.cooking.kitchen.CookOutcome;
import pia.cooking.kitchen.CookPlan;
import pia.cooking.kitchen.Kitchen;
import pia.cooking.kitchen.Recipe;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 콘텐츠 모듈 (담당: Sonnet). — 뼈대 스텁, 구현 예정.
 * 레시피 로딩·매칭, 등급 계산, 실패작, 요리 아이템과 먹었을 때 버프, 레시피북 GUI, recipes.yml / items.yml.
 */
public final class ContentModule {

    private final CookingPlugin plugin;

    public ContentModule(CookingPlugin plugin) {
        this.plugin = plugin;
    }

    public void enable() {
    }

    public void disable() {
    }

    public void reload() {
    }

    public Kitchen kitchen() {
        return new Kitchen() {
            @Override
            public Optional<CookPlan> plan(String stationId, List<ItemStack> ingredients) {
                return Optional.empty();
            }

            @Override
            public CookOutcome cook(String stationId, List<ItemStack> ingredients, UUID cookerId, Block station) {
                throw new UnsupportedOperationException("content 모듈 미구현");
            }

            @Override
            public Optional<Recipe> recipe(String recipeId) {
                return Optional.empty();
            }
        };
    }
}
