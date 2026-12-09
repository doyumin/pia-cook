package pia.cooking;

import org.bukkit.plugin.java.JavaPlugin;
import pia.cooking.content.ContentModule;
import pia.cooking.item.ItemIdentity;
import pia.cooking.kitchen.Kitchen;
import pia.cooking.station.StationModule;

import java.util.Set;

/**
 * 요리 플러그인 진입점. 두 모듈을 묶기만 한다.
 * <ul>
 *   <li>{@link StationModule} — 조리 도구 블록, 조리 GUI, 조리 시간, 호퍼 (pia.cooking.station)</li>
 *   <li>{@link ContentModule} — 레시피, 등급, 요리 아이템·버프, 레시피북 (pia.cooking.content)</li>
 * </ul>
 * 두 모듈은 {@link Kitchen} 과 이 클래스의 getter 로만 서로를 안다.
 */
public final class CookingPlugin extends JavaPlugin {

    private ItemIdentity identity;
    private CookCommand command;
    private StationModule stations;
    private ContentModule content;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        // 아이템 네임스페이스는 이미 지급된 아이템의 PDC 키라서 재시작해야 바뀐다
        identity = new ItemIdentity(getConfig().getString("item-format.namespace", "pia"));
        command = new CookCommand(this);

        stations = new StationModule(this);
        content = new ContentModule(this);
        // content 는 레시피 검증에 조리 도구 ID 목록이 필요하므로 station 먼저
        stations.enable();
        content.enable();

        registerCommand("cook", "요리 플러그인 명령어", command);
        getLogger().info("요리 플러그인 활성화: 조리 도구 " + stationIds().size() + "종");
    }

    @Override
    public void onDisable() {
        if (stations != null) {
            stations.disable();
        }
        if (content != null) {
            content.disable();
        }
    }

    /** config.yml 과 각 모듈 설정을 다시 읽는다 (/cook reload). */
    public void reloadAll() {
        reloadConfig();
        stations.reload();
        content.reload();
    }

    public ItemIdentity identity() {
        return identity;
    }

    public CookCommand commands() {
        return command;
    }

    public Kitchen kitchen() {
        return content.kitchen();
    }

    public Set<String> stationIds() {
        return stations.stationIds();
    }
}
