package pia.cooking.content;

/** 조리 시간 계산 (Bukkit 타입 없음). */
public final class CookTimes {

    private CookTimes() {
    }

    /** 기본 시간(초) × 숙련도 배율. 반올림하고 최소 1초. 배율이 이상한 값이면 1배로 본다. */
    public static int scale(int baseSeconds, double multiplier) {
        double m = Double.isFinite(multiplier) && multiplier > 0 ? multiplier : 1.0;
        return (int) Math.max(1, Math.round(baseSeconds * m));
    }
}
