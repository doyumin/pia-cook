package pia.cooking.hook;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * 섬 플러그인 연동 지점. [공용 계약]
 * <p>
 * 섬 플러그인이 구현해서 ServicesManager 에 등록한다:
 * <pre>{@code
 * getServer().getServicesManager().register(IslandHook.class, impl, plugin, ServicePriority.Normal);
 * }</pre>
 * 등록이 없으면 {@link Hooks#island()} 가 기본값(모두 허용, 보너스 0)을 준다.
 */
public interface IslandHook {

    /** 조리 도구 사용 권한 (섬장·부섬장·섬원·알바, 섬장이 계급별로 설정). */
    boolean canUseStation(Player player, Block station);

    /** 조리 도구 설치 권한. */
    boolean canPlaceStation(Player player, Block station);

    /** 섬 업그레이드 "좋은 등급 확률 증가" 보너스. 0.05 = +5%p. 위치로 섬을 판단 (호퍼 자동 조리도 적용). */
    double gradeBonus(Block station);
}
