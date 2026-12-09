package pia.cooking.content;

/** 한 번 불러온 콘텐츠 전체. 불변이라서 reload 때 통째로 교체한다. */
public record ContentData(ContentConfig config, ItemCatalog items, RecipeBook recipes, GradeCalculator grades) {

    public static ContentData empty() {
        ContentConfig config = ContentConfig.defaults();
        return new ContentData(config, ItemCatalog.empty(), RecipeBook.EMPTY,
                new GradeCalculator(config.grade(), ContentData::roll));
    }

    static double roll() {
        return java.util.concurrent.ThreadLocalRandom.current().nextDouble();
    }
}
