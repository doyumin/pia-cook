package pia.cooking.hook;

import java.util.UUID;

/**
 * 숙련도·스킬 연동 지점. [공용 계약]
 * <p>
 * 숙련도 시스템을 누가 만들지 미정이라 인터페이스만 둔다. 숙련도 경험치 지급은
 * {@link pia.cooking.api.CookCollectEvent} 를 들어서 처리하면 된다.
 * 등록이 없으면 기본값(보너스 0, 시간 배율 1)을 쓴다.
 */
public interface MasteryHook {

    /** 스킬로 얻는 등급 상승 확률 보너스. cookerId 가 null(호퍼 자동 조리)이어도 호출될 수 있다. */
    double gradeBonus(UUID cookerId);

    /** 조리 시간 배율. 0.8 = 20% 단축. */
    double cookTimeMultiplier(UUID cookerId);
}
