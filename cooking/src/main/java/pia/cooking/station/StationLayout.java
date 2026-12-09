package pia.cooking.station;

record StationLayout(int ingredients) {
    StationLayout {
        if (ingredients < 1 || ingredients > 52) {
            throw new IllegalArgumentException("ingredient-slots must be between 1 and 52");
        }
    }

    int output() {
        return ingredients;
    }

    int button() {
        return ingredients + 1;
    }

    int size() {
        return ((button() + 9) / 9) * 9;
    }

    boolean isIngredient(int rawSlot) {
        return rawSlot >= 0 && rawSlot < ingredients;
    }
}
