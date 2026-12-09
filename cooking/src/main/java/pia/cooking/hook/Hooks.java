package pia.cooking.hook;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

import java.util.UUID;

/** ServicesManager 에 등록된 연동 구현을 찾고, 없으면 기본값을 준다. */
public final class Hooks {

    private static final IslandHook DEFAULT_ISLAND = new IslandHook() {
        @Override
        public boolean canUseStation(Player player, Block station) {
            return true;
        }

        @Override
        public boolean canPlaceStation(Player player, Block station) {
            return true;
        }

        @Override
        public double gradeBonus(Block station) {
            return 0;
        }
    };

    private static final MasteryHook DEFAULT_MASTERY = new MasteryHook() {
        @Override
        public double gradeBonus(UUID cookerId) {
            return 0;
        }

        @Override
        public double cookTimeMultiplier(UUID cookerId) {
            return 1.0;
        }
    };

    private Hooks() {
    }

    public static IslandHook island() {
        IslandHook hook = Bukkit.getServicesManager().load(IslandHook.class);
        return hook != null ? hook : DEFAULT_ISLAND;
    }

    public static MasteryHook mastery() {
        MasteryHook hook = Bukkit.getServicesManager().load(MasteryHook.class);
        return hook != null ? hook : DEFAULT_MASTERY;
    }
}
