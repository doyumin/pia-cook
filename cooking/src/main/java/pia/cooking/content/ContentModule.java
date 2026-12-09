package pia.cooking.content;

import org.bukkit.Bukkit;
import org.bukkit.event.HandlerList;
import pia.cooking.CookingPlugin;
import pia.cooking.kitchen.Kitchen;

/**
 * 콘텐츠 모듈: 레시피 로딩·매칭, 등급 계산, 실패작, 요리 아이템과 먹었을 때 버프, 레시피북 GUI.
 * 설정 파일: content.yml(등급·실패작·조리 도구 이름), items.yml(아이템·버프), recipes.yml(레시피).
 */
public final class ContentModule {

    private final CookingPlugin plugin;
    private final ContentLoader loader;
    private final ItemFactory factory;
    private final ContentKitchen kitchen;
    private final RecipeBookGui gui;
    private final EatingListener eating;

    public ContentModule(CookingPlugin plugin) {
        this.plugin = plugin;
        this.loader = new ContentLoader(plugin);
        this.factory = new ItemFactory(plugin::identity);
        // Kitchen 은 한 번만 만들고 reload 로는 내부 데이터만 교체한다 (station 이 참조를 들고 있어도 안전)
        this.kitchen = new ContentKitchen(plugin::identity, factory);
        this.gui = new RecipeBookGui(kitchen::data, factory);
        this.eating = new EatingListener(plugin::identity, kitchen::data);
    }

    public void enable() {
        loader.saveDefaults();
        load();
        Bukkit.getPluginManager().registerEvents(eating, plugin);
        Bukkit.getPluginManager().registerEvents(gui, plugin);
        new ContentCommands(kitchen::data, factory, gui).registerAll(plugin.commands());
    }

    public void disable() {
        gui.closeAll();
        HandlerList.unregisterAll(eating);
        HandlerList.unregisterAll(gui);
    }

    /** 설정 파일을 다시 읽는다. 실패하면 이전 데이터를 그대로 쓴다. */
    public void reload() {
        loader.saveDefaults();
        load();
    }

    private void load() {
        try {
            kitchen.swap(loader.load(plugin.stationIds()));
        } catch (Exception e) {
            plugin.getLogger().severe("요리 콘텐츠 설정을 불러오지 못했습니다. 이전 설정을 계속 사용합니다: " + e.getMessage());
        }
    }

    public Kitchen kitchen() {
        return kitchen;
    }
}
