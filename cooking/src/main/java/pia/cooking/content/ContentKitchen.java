package pia.cooking.content;

import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;
import pia.cooking.hook.Hooks;
import pia.cooking.item.ItemIdentity;
import pia.cooking.kitchen.CookOutcome;
import pia.cooking.kitchen.CookPlan;
import pia.cooking.kitchen.Kitchen;
import pia.cooking.kitchen.Recipe;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * {@link Kitchen} 구현. 생성 직후부터 reload 이후까지 같은 인스턴스를 계속 쓴다.
 * 내부 데이터는 통째로 교체되는 스냅샷이라서, reload 중에도 조리가 반쯤 불러온 상태를 보지 않는다.
 */
final class ContentKitchen implements Kitchen {

    static final String FAILED_NAME = "정체불명의 요리";

    private final Supplier<ItemIdentity> identity;
    private final ItemFactory factory;
    private volatile ContentData data = ContentData.empty();

    ContentKitchen(Supplier<ItemIdentity> identity, ItemFactory factory) {
        this.identity = identity;
        this.factory = factory;
    }

    ContentData data() {
        return data;
    }

    void swap(ContentData next) {
        this.data = next;
    }

    @Override
    public Optional<CookPlan> plan(String stationId, List<ItemStack> ingredients) {
        Ingredients tally = tally(ingredients);
        if (tally.isEmpty()) {
            return Optional.empty();
        }
        ContentData snapshot = data;
        Optional<Recipe> match = snapshot.recipes().match(stationId, tally.counts());
        return Optional.of(match
                .map(recipe -> new CookPlan(recipe, recipe.name(), recipe.cookSeconds()))
                .orElseGet(() -> new CookPlan(null, FAILED_NAME, snapshot.config().failCookSeconds())));
    }

    @Override
    public CookOutcome cook(String stationId, List<ItemStack> ingredients, UUID cookerId, Block station) {
        Ingredients tally = tally(ingredients);
        if (tally.isEmpty()) {
            throw new IllegalArgumentException("재료가 하나도 없습니다");
        }
        ContentData snapshot = data;
        double timeMultiplier = Hooks.mastery().cookTimeMultiplier(cookerId);
        Recipe recipe = snapshot.recipes().match(stationId, tally.counts()).orElse(null);
        ItemDef resultDef = recipe == null ? null : snapshot.items().get(recipe.resultId());

        if (recipe == null || resultDef == null) {
            ItemStack failed = factory.create(snapshot.items().failedDish(), Grade.MIN, 1);
            return new CookOutcome(null, failed, Grade.MIN,
                    CookTimes.scale(snapshot.config().failCookSeconds(), timeMultiplier));
        }

        double bonus = (station == null ? 0 : Hooks.island().gradeBonus(station))
                + Hooks.mastery().gradeBonus(cookerId);
        int grade = snapshot.grades().calculate(tally.entries(), recipe.mainIngredient(), bonus);
        ItemStack result = factory.create(resultDef, grade, recipe.resultAmount());
        return new CookOutcome(recipe, result, grade, CookTimes.scale(recipe.cookSeconds(), timeMultiplier));
    }

    @Override
    public Optional<Recipe> recipe(String recipeId) {
        return data.recipes().byId(recipeId);
    }

    private Ingredients tally(List<ItemStack> stacks) {
        Ingredients tally = new Ingredients();
        ItemIdentity ids = identity.get();
        for (ItemStack stack : stacks) {
            if (stack == null || stack.isEmpty()) {
                continue;
            }
            tally.add(ids.idOf(stack), ids.gradeOf(stack), stack.getAmount());
        }
        return tally;
    }
}
