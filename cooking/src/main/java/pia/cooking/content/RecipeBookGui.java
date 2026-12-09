package pia.cooking.content;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ItemType;
import pia.cooking.kitchen.Recipe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * /cook recipes — 조리 도구별로 묶인 읽기 전용 레시피북.
 * 이 인벤토리와 관련된 모든 클릭·드래그는 취소한다 (아래쪽 인벤토리에서의 shift 클릭·숫자키 교체 포함).
 */
final class RecipeBookGui implements Listener {

    private static final int SIZE = 54;
    private static final int ROWS_PER_PAGE = 5;
    private static final int SLOT_PREV = 45;
    private static final int SLOT_INFO = 49;
    private static final int SLOT_NEXT = 53;

    private static final Component TITLE = Component.text("요리책");

    /** 레시피북 인벤토리 표식. 현재 페이지를 들고 있다. */
    private static final class BookHolder implements InventoryHolder {
        private Inventory inventory;
        private int page;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private final Supplier<ContentData> data;
    private final ItemFactory factory;

    RecipeBookGui(Supplier<ContentData> data, ItemFactory factory) {
        this.data = data;
        this.factory = factory;
    }

    void open(Player player, int page) {
        BookHolder holder = new BookHolder();
        holder.inventory = Bukkit.createInventory(holder, SIZE, TITLE);
        render(holder, page);
        player.openInventory(holder.inventory);
    }

    /** 플러그인 비활성화 때: 리스너가 사라지기 전에 열린 레시피북을 모두 닫는다. */
    void closeAll() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (isBook(player.getOpenInventory().getTopInventory())) {
                player.closeInventory();
            }
        }
    }

    private static boolean isBook(Inventory inventory) {
        return inventory.getHolder(false) instanceof BookHolder;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        Inventory top = event.getView().getTopInventory();
        if (!(top.getHolder(false) instanceof BookHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (event.getClickedInventory() != top) {
            return;
        }
        switch (event.getRawSlot()) {
            case SLOT_PREV -> render(holder, holder.page - 1);
            case SLOT_NEXT -> render(holder, holder.page + 1);
            default -> {
            }
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (isBook(event.getView().getTopInventory())) {
            event.setCancelled(true);
        }
    }

    // ---- 화면 구성 ----

    private void render(BookHolder holder, int requestedPage) {
        ContentData snapshot = data.get();
        Map<String, List<Recipe>> grouped = snapshot.recipes().groupedByStation();
        List<String> stationIds = new ArrayList<>(grouped.keySet());
        List<Integer> sizes = stationIds.stream().map(id -> grouped.get(id).size()).toList();
        List<List<BookLayout.Row>> pages = BookLayout.pages(sizes, ROWS_PER_PAGE);

        holder.page = Math.max(0, Math.min(pages.size() - 1, requestedPage));
        Inventory inventory = holder.inventory;
        inventory.clear();

        int rowIndex = 0;
        for (BookLayout.Row row : pages.get(holder.page)) {
            String stationId = stationIds.get(row.section());
            List<Recipe> recipes = grouped.get(stationId);
            int base = rowIndex * 9;
            inventory.setItem(base, stationItem(snapshot, stationId, recipes.size()));
            for (int i = row.from(); i < row.to(); i++) {
                inventory.setItem(base + 1 + (i - row.from()), recipeItem(snapshot, recipes.get(i)));
            }
            rowIndex++;
        }

        if (pages.isEmpty() || snapshot.recipes().all().isEmpty()) {
            inventory.setItem(22, simple(ItemType.BARRIER, Component.text("등록된 레시피가 없습니다", NamedTextColor.RED)));
        }
        if (holder.page > 0) {
            inventory.setItem(SLOT_PREV, simple(ItemType.ARROW, Component.text("이전 페이지", NamedTextColor.YELLOW)));
        }
        inventory.setItem(SLOT_INFO, simple(ItemType.BOOK,
                Component.text("페이지 " + (holder.page + 1) + " / " + pages.size(), NamedTextColor.WHITE)));
        if (holder.page < pages.size() - 1) {
            inventory.setItem(SLOT_NEXT, simple(ItemType.ARROW, Component.text("다음 페이지", NamedTextColor.YELLOW)));
        }
    }

    private ItemStack stationItem(ContentData snapshot, String stationId, int recipeCount) {
        ContentConfig.StationInfo info = snapshot.config().station(stationId);
        return factory.display(info.icon(), null, 1,
                Component.text(info.name(), NamedTextColor.GOLD, TextDecoration.BOLD),
                List.of(line(Component.text("레시피 " + recipeCount + "개", NamedTextColor.GRAY))));
    }

    private ItemStack recipeItem(ContentData snapshot, Recipe recipe) {
        ItemDef result = snapshot.items().get(recipe.resultId());
        List<Component> lore = new ArrayList<>();
        lore.add(line(Component.text("조리 도구: " + snapshot.config().station(recipe.station()).name(), NamedTextColor.GRAY)));
        lore.add(line(Component.text("재료", NamedTextColor.YELLOW)));
        recipe.ingredients().entrySet().stream()
                .sorted(Comparator
                        .comparing((Map.Entry<String, Integer> e) -> !e.getKey().equals(recipe.mainIngredient()))
                        .thenComparing(Map.Entry::getKey))
                .forEach(entry -> {
                    Component text = Component.text("  • ", NamedTextColor.GRAY)
                            .append(ingredientName(snapshot, entry.getKey()).color(NamedTextColor.WHITE))
                            .append(Component.text(" ×" + entry.getValue(), NamedTextColor.WHITE));
                    if (entry.getKey().equals(recipe.mainIngredient())) {
                        text = text.append(Component.text(" (주재료)", NamedTextColor.DARK_AQUA));
                    }
                    lore.add(line(text));
                });
        lore.add(line(Component.text("조리 시간: " + recipe.cookSeconds() + "초", NamedTextColor.GRAY)));
        return factory.display(result.type(), result.model(), recipe.resultAmount(),
                Component.text(recipe.name(), NamedTextColor.WHITE), lore);
    }

    private static Component ingredientName(ContentData snapshot, String id) {
        ItemDef custom = snapshot.items().get(id);
        if (custom != null) {
            return Component.text(custom.name());
        }
        ItemType vanilla = ItemCatalog.vanillaType(id);
        return vanilla != null ? Component.translatable(vanilla) : Component.text(id);
    }

    private ItemStack simple(ItemType type, Component name) {
        return factory.display(type, null, 1, name, List.of());
    }

    private static Component line(Component component) {
        return component.decoration(TextDecoration.ITALIC, false);
    }
}
