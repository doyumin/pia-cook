package pia.cooking.content;

/** 등급 표기 (Bukkit 타입 없음). 등급은 1~5 다. */
public final class Grade {

    public static final int MIN = 1;
    public static final int MAX = 5;

    private static final String[] NAMES = {"일반", "고급", "희귀", "영웅", "전설"};

    private Grade() {
    }

    public static int clamp(int grade) {
        return Math.max(MIN, Math.min(MAX, grade));
    }

    public static String name(int grade) {
        return NAMES[clamp(grade) - MIN];
    }

    /** ★★★☆☆ 형태. */
    public static String stars(int grade) {
        int g = clamp(grade);
        return "★".repeat(g) + "☆".repeat(MAX - g);
    }

    /**
     * 먹었을 때 버프 지속시간(틱). 등급이 1 올라갈 때마다 기본 시간의 perGrade(기본 25%) 가 더해진다.
     * 최소 1틱.
     */
    public static int scaledDurationTicks(int seconds, int grade, double perGrade) {
        double multiplier = 1.0 + Math.max(0.0, perGrade) * (clamp(grade) - MIN);
        long ticks = Math.round(seconds * 20.0 * multiplier);
        return (int) Math.max(1, Math.min(Integer.MAX_VALUE, ticks));
    }
}
