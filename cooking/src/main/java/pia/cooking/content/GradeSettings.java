package pia.cooking.content;

/**
 * 등급 계산 설정 (content.yml 의 grade 항목).
 *
 * @param mainIngredientWeight 주재료 한 개가 평균에서 차지하는 가중치 (다른 재료는 1)
 * @param upgradeChance        등급 +1 확률 (0~1)
 * @param greatSuccessChance   대성공(+2) 확률 (0~1)
 */
public record GradeSettings(double mainIngredientWeight, double upgradeChance, double greatSuccessChance) {

    public static final GradeSettings DEFAULT = new GradeSettings(2.0, 0.10, 0.01);

    public GradeSettings {
        mainIngredientWeight = Double.isFinite(mainIngredientWeight) && mainIngredientWeight > 0
                ? mainIngredientWeight : DEFAULT.mainIngredientWeight;
        upgradeChance = clamp01(upgradeChance);
        greatSuccessChance = clamp01(greatSuccessChance);
    }

    private static double clamp01(double value) {
        if (!Double.isFinite(value)) {
            return 0;
        }
        return Math.max(0, Math.min(1, value));
    }
}
