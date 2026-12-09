package pia.cooking.kitchen;

/**
 * 조리를 시작하면 무엇이 나올지에 대한 미리보기 (등급은 아직 안 정해짐). [공용 계약]
 *
 * @param recipe      일치하는 레시피. null 이면 실패작
 * @param displayName 버튼 등에 보여줄 이름 (레시피 이름 또는 "정체불명의 요리")
 * @param cookSeconds 기본 조리 시간(초). 숙련도 보정 전 값이라 실제 {@link CookOutcome#cookSeconds()} 와 다를 수 있다
 */
public record CookPlan(Recipe recipe, String displayName, int cookSeconds) {

    public boolean failed() {
        return recipe == null;
    }
}
