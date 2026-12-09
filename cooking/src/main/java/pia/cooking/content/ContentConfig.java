package pia.cooking.content;

import org.bukkit.inventory.ItemType;

import java.util.Map;

/**
 * content.yml 내용.
 *
 * @param failCookSeconds             실패작 조리 시간(초)
 * @param eatingDurationBonusPerGrade 먹을 때 버프 지속시간이 등급 1 당 늘어나는 비율 (0.25 = +25%)
 * @param stations                    조리 도구 ID → 레시피북에 보일 이름·아이콘
 */
public record ContentConfig(GradeSettings grade, int failCookSeconds, double eatingDurationBonusPerGrade,
                            Map<String, StationInfo> stations) {

    public record StationInfo(String name, ItemType icon) {
    }

    public ContentConfig {
        stations = Map.copyOf(stations);
    }

    public static ContentConfig defaults() {
        return new ContentConfig(GradeSettings.DEFAULT, 8, 0.25, Map.of());
    }

    /** 조리 도구 표시 정보. 설정에 없으면 ID 를 이름으로, 통을 아이콘으로 쓴다. */
    public StationInfo station(String stationId) {
        StationInfo info = stations.get(stationId);
        return info != null ? info : new StationInfo(stationId, ItemType.BARREL);
    }
}
