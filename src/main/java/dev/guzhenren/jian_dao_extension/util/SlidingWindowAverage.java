package dev.guzhenren.jian_dao_extension.util;

import java.util.Arrays;

public final class SlidingWindowAverage {
    private final int[] samples;
    private int sampleCount;
    private int nextIndex;
    private long runningSum;

    public SlidingWindowAverage(int windowSize) {
        if (windowSize <= 0) {
            throw new IllegalArgumentException("windowSize must be greater than zero");
        }

        this.samples = new int[windowSize];
    }

    public void addSample(int sample) {
        if (this.sampleCount == this.samples.length) {
            this.runningSum -= this.samples[this.nextIndex];
        } else {
            this.sampleCount++;
        }

        this.samples[this.nextIndex] = sample;
        this.runningSum += sample;
        this.nextIndex = (this.nextIndex + 1) % this.samples.length;
    }

    public double average() {
        return this.sampleCount == 0 ? 0.0D : (double) this.runningSum / this.sampleCount;
    }

    public int size() {
        return this.sampleCount;
    }

    public int capacity() {
        return this.samples.length;
    }

    public void clear() {
        Arrays.fill(this.samples, 0);
        this.sampleCount = 0;
        this.nextIndex = 0;
        this.runningSum = 0L;
    }
}
