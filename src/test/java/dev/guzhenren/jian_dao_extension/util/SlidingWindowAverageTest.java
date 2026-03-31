package dev.guzhenren.jian_dao_extension.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class SlidingWindowAverageTest {
    @Test
    void startsEmpty() {
        SlidingWindowAverage average = new SlidingWindowAverage(4);

        assertEquals(0.0D, average.average());
        assertEquals(0, average.size());
        assertEquals(4, average.capacity());
    }

    @Test
    void averagesOnlyTheSamplesThatExist() {
        SlidingWindowAverage average = new SlidingWindowAverage(4);

        average.addSample(3);
        average.addSample(9);

        assertEquals(6.0D, average.average());
        assertEquals(2, average.size());
    }

    @Test
    void evictsTheOldestValueWhenTheWindowIsFull() {
        SlidingWindowAverage average = new SlidingWindowAverage(3);

        average.addSample(2);
        average.addSample(4);
        average.addSample(6);
        average.addSample(10);

        assertEquals((4.0D + 6.0D + 10.0D) / 3.0D, average.average());
        assertEquals(3, average.size());
    }

    @Test
    void clearResetsAllState() {
        SlidingWindowAverage average = new SlidingWindowAverage(2);

        average.addSample(5);
        average.addSample(7);
        average.clear();

        assertEquals(0.0D, average.average());
        assertEquals(0, average.size());
    }

    @Test
    void rejectsNonPositiveWindowSizes() {
        assertThrows(IllegalArgumentException.class, () -> new SlidingWindowAverage(0));
        assertThrows(IllegalArgumentException.class, () -> new SlidingWindowAverage(-2));
    }
}
