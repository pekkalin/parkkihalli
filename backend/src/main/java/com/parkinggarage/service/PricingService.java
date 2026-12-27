package com.parkinggarage.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;

@Service
public class PricingService {

    private static final int SECONDS_PER_MINUTE = 60;
    private static final int MINUTES_PER_HOUR = 60;

    private final int firstTierHours;
    private final long firstTierPriceCentsPerBlock;
    private final long secondTierPriceCentsPerBlock;
    private final int blockMinutes;

    public PricingService(
            @Value("${parking.first-tier-hours}") int firstTierHours,
            @Value("${parking.first-tier-price-cents-per-block}") long firstTierPriceCentsPerBlock,
            @Value("${parking.second-tier-price-cents-per-block}") long secondTierPriceCentsPerBlock,
            @Value("${parking.block-minutes}") int blockMinutes) {
        this.firstTierHours = firstTierHours;
        this.firstTierPriceCentsPerBlock = firstTierPriceCentsPerBlock;
        this.secondTierPriceCentsPerBlock = secondTierPriceCentsPerBlock;
        this.blockMinutes = blockMinutes;
    }

    public long calculatePriceCents(Duration duration) {
        if (duration.isNegative()) {
            throw new IllegalArgumentException("Duration cannot be negative");
        }

        long blockSeconds = (long) blockMinutes * SECONDS_PER_MINUTE;
        long totalBlocks = ceilDiv(duration.toSeconds(), blockSeconds);

        if (totalBlocks == 0) {
            totalBlocks = 1;
        }

        long firstTierBlocks = (long) firstTierHours * MINUTES_PER_HOUR / blockMinutes;
        long blocksInFirstTier = Math.min(totalBlocks, firstTierBlocks);
        long blocksInSecondTier = Math.max(totalBlocks - firstTierBlocks, 0);

        return blocksInFirstTier * firstTierPriceCentsPerBlock
                + blocksInSecondTier * secondTierPriceCentsPerBlock;
    }

    private static long ceilDiv(long numerator, long denominator) {
        return (numerator + denominator - 1) / denominator;
    }
}
