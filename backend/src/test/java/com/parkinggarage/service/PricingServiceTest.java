package com.parkinggarage.service;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class PricingServiceTest {

    private final PricingService pricingService = new PricingService(3, 50, 30, 10);

    @Test
    void zeroDurationBillsOneStartedBlock() {
        assertThat(pricingService.calculatePriceCents(Duration.ZERO)).isEqualTo(50);
    }

    @Test
    void exactlyTenMinutesBillsOneBlock() {
        assertThat(pricingService.calculatePriceCents(Duration.ofMinutes(10))).isEqualTo(50);
    }

    @Test
    void elevenMinutesBillsTwoStartedBlocks() {
        assertThat(pricingService.calculatePriceCents(Duration.ofMinutes(11))).isEqualTo(100);
    }

    @Test
    void exactlyThreeHoursBillsEighteenBlocksAtFirstTier() {
        assertThat(pricingService.calculatePriceCents(Duration.ofHours(3))).isEqualTo(18 * 50L);
    }

    @Test
    void secondsIntoANewBlockStartThatBlock() {
        // a block is *started*, so 10 min 1 s is already into the second one
        assertThat(pricingService.calculatePriceCents(Duration.ofMinutes(10).plusSeconds(1)))
                .isEqualTo(100);
        assertThat(pricingService.calculatePriceCents(Duration.ofMinutes(10).plusSeconds(59)))
                .isEqualTo(100);
    }

    @Test
    void secondsAreNotDroppedAtTierBoundary() {
        assertThat(pricingService.calculatePriceCents(Duration.ofHours(3).plusSeconds(1)))
                .isEqualTo(18 * 50L + 30L);
    }

    @Test
    void oneSecondBillsOneStartedBlock() {
        assertThat(pricingService.calculatePriceCents(Duration.ofSeconds(1))).isEqualTo(50);
    }

    @Test
    void readmeExample() {
        // 3 h 5 min = 18 blocks @ 50c + 1 block @ 30c = 9.30 EUR
        assertThat(pricingService.calculatePriceCents(Duration.ofHours(3).plusMinutes(5)))
                .isEqualTo(930L);
    }

    @Test
    void fourHoursBillsFirstTierPlusOneHourSecondTier() {
        // 18 blocks @ 50c + 6 blocks @ 30c
        assertThat(pricingService.calculatePriceCents(Duration.ofHours(4)))
                .isEqualTo(18 * 50L + 6 * 30L);
    }
}
