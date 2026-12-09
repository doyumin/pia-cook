package pia.cooking.api;

import org.bukkit.block.Block;
import org.bukkit.event.Cancellable;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import pia.cooking.kitchen.CookPlan;

import java.util.UUID;

/**
 * 조리를 시작하기 직전 (재료 소모 전). 취소하면 조리하지 않는다. [공용 계약]
 * 발생: station 모듈.
 */
public final class CookStartEvent extends Event implements Cancellable {

    private static final HandlerList HANDLERS = new HandlerList();

    private final Block station;
    private final String stationId;
    private final CookPlan plan;
    private final UUID cookerId;
    private boolean cancelled;

    public CookStartEvent(Block station, String stationId, CookPlan plan, UUID cookerId) {
        this.station = station;
        this.stationId = stationId;
        this.plan = plan;
        this.cookerId = cookerId;
    }

    public Block station() {
        return station;
    }

    public String stationId() {
        return stationId;
    }

    public CookPlan plan() {
        return plan;
    }

    /** 조리를 시작한 플레이어. 호퍼 자동 조리면 null. */
    public UUID cookerId() {
        return cookerId;
    }

    public boolean automated() {
        return cookerId == null;
    }

    @Override
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public void setCancelled(boolean cancel) {
        this.cancelled = cancel;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
