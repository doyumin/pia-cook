package pia.cooking.kitchen;

import org.bukkit.inventory.ItemStack;

/**
 * 조리 결과. 조리 시작 순간에 확정되어 조리 도구에 저장된다. [공용 계약]
 *
 * @param recipe      일치한 레시피. null 이면 실패작
 * @param result      결과 아이템 (등급 포함)
 * @param grade       결과 등급 1~5
 * @param cookSeconds 실제 조리 시간(초). 숙련도 보정 적용 후 값
 */
public record CookOutcome(Recipe recipe, ItemStack result, int grade, int cookSeconds) {

    public boolean failed() {
        return recipe == null;
    }
}
