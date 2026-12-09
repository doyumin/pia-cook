package pia.cooking.kitchen;

import org.bukkit.block.Block;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * "재료 → 요리" 규칙. [공용 계약]
 * <p>
 * 구현: content 모듈 (레시피, 등급, 요리 아이템).
 * 사용: station 모듈 (조리 도구는 재료를 보관하고 시간을 잴 뿐, 무엇이 나올지는 여기에 묻는다).
 */
public interface Kitchen {

    /**
     * 재료로 무엇이 만들어질지 미리 본다. 조리를 시작하지 않으며 난수도 쓰지 않는다.
     *
     * @param stationId   조리 도구 타입 ID
     * @param ingredients 재료 칸의 아이템들 (null/빈 칸 포함 가능)
     * @return 재료가 하나도 없으면 empty. 레시피와 안 맞으면 실패작 plan
     */
    Optional<CookPlan> plan(String stationId, List<ItemStack> ingredients);

    /**
     * 실제 조리: 등급을 굴리고 결과 아이템을 만든다.
     * 재료를 소모하고 결과를 보관하는 것은 호출자(조리 도구)의 책임이다.
     *
     * @param cookerId 조리를 시작한 플레이어. 호퍼 자동 조리면 null
     * @param station  조리 도구 블록 (섬 보너스 조회용)
     * @throws IllegalArgumentException 재료가 하나도 없을 때
     */
    CookOutcome cook(String stationId, List<ItemStack> ingredients, UUID cookerId, Block station);

    /** 레시피 ID 로 조회 (재시작 후 저장된 조리 상태에서 Recipe 를 복원할 때). 없으면 empty. */
    Optional<Recipe> recipe(String recipeId);
}
