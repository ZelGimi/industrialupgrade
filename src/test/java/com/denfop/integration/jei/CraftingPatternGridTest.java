package com.denfop.integration.jei;

import org.junit.jupiter.api.Test;

import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class CraftingPatternGridTest {

    @Test
    void alignsCompactRowsAndColumnsLikeJei() {
        assertArrayEquals(new int[]{4}, slots(1, 1));
        assertArrayEquals(new int[]{1, 4, 7}, slots(1, 3));
        assertArrayEquals(new int[]{3, 4}, slots(2, 1));
        assertArrayEquals(new int[]{0, 1, 3, 4}, slots(2, 2));
        assertArrayEquals(new int[]{3, 4, 5, 6, 7, 8}, slots(3, 2));
    }

    @Test
    void rejectsCoordinatesOutsideTheRecipe() {
        assertThrows(IllegalArgumentException.class, () -> CraftingPatternGrid.slot(0, 4, 1));
        assertThrows(IllegalArgumentException.class, () -> CraftingPatternGrid.slot(2, 1, 2));
    }

    private static int[] slots(int width, int height) {
        return IntStream.range(0, width * height)
                .map(index -> CraftingPatternGrid.slot(index, width, height))
                .toArray();
    }
}
