package pia.cooking.content;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GradeCalculatorTest {

    private static final GradeSettings SETTINGS = new GradeSettings(2.0, 0.10, 0.01);

    /** roll 값을 고정한 계산기. 0.5 는 대성공·상승 모두 실패하는 값. */
    private static GradeCalculator calc(double roll) {
        return new GradeCalculator(SETTINGS, () -> roll);
    }

    private static Ingredients.Entry e(String id, int grade, int count) {
        return new Ingredients.Entry(id, grade, count);
    }

    @Test
    void allSameGradeKeepsGradeWithoutBonus() {
        assertEquals(3, calc(0.5).calculate(List.of(e("a", 3, 2), e("b", 3, 1)), "a", 0));
    }

    @Test
    void baseGradeIsWeightedAverageFlooredWithMainWeight() {
        // 주재료 a(5등급) 1개 가중치 2, b(1등급) 2개 가중치 2 → (10 + 2) / 4 = 3.0
        assertEquals(3, calc(0.5).baseGrade(List.of(e("a", 5, 1), e("b", 1, 2)), "a"));
        // 주재료가 b 면 b 가 가중치 2배: a 1개 5, b 2개 가중치 4 → (5 + 4) / 5 = 1.8 → 1
        assertEquals(1, calc(0.5).baseGrade(List.of(e("a", 5, 1), e("b", 1, 2)), "b"));
    }

    @Test
    void weightedAverageIsFlooredNotRounded() {
        // (3*2 + 2*1) / 3 = 2.666 → 2
        assertEquals(2, calc(0.5).baseGrade(List.of(e("m", 3, 1), e("x", 2, 1)), "m"));
    }

    @Test
    void floatingPointNoiseDoesNotDropAGrade() {
        // 0.1 같은 가중치로 합이 2.9999999 가 되어도 3 으로 본다
        GradeCalculator c = new GradeCalculator(new GradeSettings(0.1, 0.1, 0.01), () -> 0.5);
        assertEquals(3, c.baseGrade(List.of(e("m", 3, 3), e("x", 3, 7)), "m"));
    }

    @Test
    void upgradeRollRaisesByOneWithinCap() {
        // 2등급 재료 + 3등급 재료: 기본 2, 상한 4. roll 0.05 < 상승 10% → 3
        assertEquals(3, calc(0.05).calculate(List.of(e("a", 2, 1), e("b", 2, 1), e("c", 3, 1)), "a", 0));
    }

    @Test
    void rollJustAtUpgradeChanceFails() {
        assertEquals(1, calc(0.10).calculate(List.of(e("a", 1, 1)), "a", 0));
    }

    @Test
    void bonusChanceRaisesUpgradeThreshold() {
        List<Ingredients.Entry> items = List.of(e("a", 1, 1));
        assertEquals(1, calc(0.12).calculate(items, "a", 0));
        assertEquals(2, calc(0.12).calculate(items, "a", 0.05));
    }

    @Test
    void negativeOrNanBonusIsIgnored() {
        List<Ingredients.Entry> items = List.of(e("a", 1, 1));
        assertEquals(2, calc(0.05).calculate(items, "a", Double.NaN));
        assertEquals(2, calc(0.05).calculate(items, "a", -0.5));
    }

    @Test
    void greatSuccessAddsTwo() {
        // 1등급 + 3등급 혼합: 기본 (1*2 + 3*1)/3 = 1.67 → 1, 상한 4 → 대성공 +2 = 3
        assertEquals(3, calc(0.005).calculate(List.of(e("m", 1, 1), e("x", 3, 1)), "m", 0));
    }

    @Test
    void greatSuccessIsCappedByBestIngredientPlusOne() {
        // 모두 1등급: 상한 2. 대성공이어도 1 + 2 = 3 이 아니라 2
        assertEquals(2, calc(0.0).calculate(List.of(e("a", 1, 1), e("b", 1, 2)), "a", 0));
    }

    @Test
    void neverExceedsMaxGrade() {
        assertEquals(5, calc(0.0).calculate(List.of(e("a", 5, 1)), "a", 0));
        assertEquals(5, calc(0.05).calculate(List.of(e("a", 5, 1)), "a", 1.0));
    }

    @Test
    void greatSuccessTakesPriorityOverUpgrade() {
        // 기본 2, 상한 4. roll 0.1 은 대성공 50% 안 → +2 = 4
        GradeCalculator great = new GradeCalculator(new GradeSettings(2.0, 1.0, 0.5), () -> 0.1);
        assertEquals(4, great.calculate(List.of(e("a", 2, 1), e("b", 3, 1)), "a", 0));
        // 대성공 확률 0 이면 같은 roll 로 +1 만
        GradeCalculator upgrade = new GradeCalculator(new GradeSettings(2.0, 1.0, 0.0), () -> 0.1);
        assertEquals(3, upgrade.calculate(List.of(e("a", 2, 1), e("b", 3, 1)), "a", 0));
    }

    @Test
    void emptyIngredientsGiveMinimumGrade() {
        assertEquals(1, calc(0.5).baseGrade(List.of(), "a"));
    }

    @Test
    void settingsAreClamped() {
        GradeSettings s = new GradeSettings(-3, 2.0, Double.NaN);
        assertEquals(2.0, s.mainIngredientWeight());
        assertEquals(1.0, s.upgradeChance());
        assertEquals(0.0, s.greatSuccessChance());
    }
}
