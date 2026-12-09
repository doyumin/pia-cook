package pia.cooking.api;

import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.inventory.ItemStack;
import pia.cooking.kitchen.Recipe;

import java.util.UUID;

/**
 * 완성된 요리 한 번(한 배치)이 조리 도구에서 꺼내졌을 때. [공용 계약]
 * 섬 경험치(recipe.islandExp), 숙련도 경험치(recipe.masteryExp), 알바 과제, 퀘스트는 이 이벤트를 듣는다.
 * 누구에게 경험치를 줄지는 듣는 쪽이 정한다 (요리한 사람 / 꺼낸 사람 / 섬).
 * 발생: station 모듈.
 */
public final class CookCollectEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Block station;
    private final Recipe recipe;
    private final ItemStack result;
    private final int grade;
    private final UUID cookerId;
    private final Player taker;

    public CookCollectEvent(Block station, Recipe recipe, ItemStack result, int grade, UUID cookerId, Player taker) {
        this.station = station;
        this.recipe = recipe;
        this.result = result;
        this.grade = grade;
        this.cookerId = cookerId;
        this.taker = taker;
    }

    public Block station() {
        return station;
    }

    /** 레시피. 실패작이면 null. */
    public Recipe recipe() {
        return recipe;
    }

    public ItemStack result() {
        return result.clone();
    }

    public int grade() {
        return grade;
    }

    /** 조리를 시작한 플레이어. 호퍼 자동 조리였으면 null. */
    public UUID cookerId() {
        return cookerId;
    }

    /** 꺼낸 플레이어. 호퍼가 꺼냈으면 null. */
    public Player taker() {
        return taker;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
