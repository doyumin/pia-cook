package pia.cooking.station;

import pia.cooking.CookingPlugin;

import java.util.Set;

/**
 * 조리 도구 모듈 (담당: Sol). — 뼈대 스텁, 구현 예정.
 * 조리 도구 블록 설치·파괴·보호, 조리 GUI, 조리 시간, 호퍼 자동화, 복사 방지, stations.yml.
 */
public final class StationModule {

    private final CookingPlugin plugin;

    public StationModule(CookingPlugin plugin) {
        this.plugin = plugin;
    }

    public void enable() {
    }

    public void disable() {
    }

    public void reload() {
    }

    /** stations.yml 에 정의된 조리 도구 타입 ID 들 (예: pot, frying_pan). */
    public Set<String> stationIds() {
        return Set.of();
    }
}
