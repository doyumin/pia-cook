package pia.cooking.content;

import java.util.Collection;
import java.util.function.DoubleSupplier;

/**
 * 조리 결과 등급 계산 (Bukkit 타입 없음). 규칙은 DESIGN.md 의 "등급 공식".
 * <ol>
 *   <li>기본 등급 = 재료 등급의 가중 평균을 내림. 재료는 개수 단위로 세고, 주재료 한 개는 가중치 mainIngredientWeight.</li>
 *   <li>난수 하나(roll, 0 이상 1 미만): roll &lt; 대성공 확률 이면 +2, 아니면 roll &lt; 상승 확률 + 보너스 이면 +1.</li>
 *   <li>상한 = 재료 중 최고 등급 + 1, 최대 5. 하한 1.</li>
 * </ol>
 */
public final class GradeCalculator {

    private static final double EPSILON = 1e-9;

    private final GradeSettings settings;
    private final DoubleSupplier roller;

    /** @param roller 0 이상 1 미만의 난수를 주는 공급자 (테스트에서는 고정값). */
    public GradeCalculator(GradeSettings settings, DoubleSupplier roller) {
        this.settings = settings;
        this.roller = roller;
    }

    public GradeSettings settings() {
        return settings;
    }

    /**
     * @param entries      재료 묶음들
     * @param mainId       주재료 ID
     * @param bonusChance  섬 + 숙련도 등급 상승 확률 보너스 (0.05 = +5%p)
     */
    public int calculate(Collection<Ingredients.Entry> entries, String mainId, double bonusChance) {
        int base = baseGrade(entries, mainId);
        int cap = Math.min(Grade.MAX, highestGrade(entries) + 1);
        return Math.min(cap, Grade.clamp(base + roll(bonusChance)));
    }

    /** 가중 평균을 내림한 기본 등급. 재료가 없으면 1. */
    public int baseGrade(Collection<Ingredients.Entry> entries, String mainId) {
        double weightSum = 0;
        double gradeSum = 0;
        for (Ingredients.Entry entry : entries) {
            double weight = entry.count() * (entry.id().equals(mainId) ? settings.mainIngredientWeight() : 1.0);
            weightSum += weight;
            gradeSum += weight * entry.grade();
        }
        if (weightSum <= 0) {
            return Grade.MIN;
        }
        return Grade.clamp((int) Math.floor(gradeSum / weightSum + EPSILON));
    }

    public static int highestGrade(Collection<Ingredients.Entry> entries) {
        return entries.stream().mapToInt(Ingredients.Entry::grade).max().orElse(Grade.MIN);
    }

    /** 확률 보너스 굴림: 0, +1, +2 중 하나. */
    private int roll(double bonusChance) {
        double bonus = Double.isFinite(bonusChance) ? Math.max(0, bonusChance) : 0;
        double roll = roller.getAsDouble();
        if (roll < settings.greatSuccessChance()) {
            return 2;
        }
        if (roll < settings.upgradeChance() + bonus) {
            return 1;
        }
        return 0;
    }
}
