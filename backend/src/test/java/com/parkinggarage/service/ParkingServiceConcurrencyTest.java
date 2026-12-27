package com.parkinggarage.service;

import com.parkinggarage.repository.ParkingSessionRepository;
import com.parkinggarage.service.exception.AlreadyParkedException;
import com.parkinggarage.service.exception.SpotOccupiedException;
import com.parkinggarage.PostgresTestBase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntConsumer;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@DirtiesContext
class ParkingServiceConcurrencyTest extends PostgresTestBase {

    private static final int ATTEMPTS = 6;

    private static final int CAPACITY = 5;

    @Autowired
    private ParkingService parkingService;

    @Autowired
    private ParkingSessionRepository parkingSessionRepository;

    @BeforeEach
    void clearSessions() {
        parkingSessionRepository.deleteAll();
    }

    @Test
    void concurrentEntryToSameSpotOnlyAllowsOneCar() throws InterruptedException {
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();

        runConcurrently(attempt -> {
            try {
                parkingService.enterGarage("RACE-" + attempt, 1);
                successCount.incrementAndGet();
            } catch (SpotOccupiedException e) {
                conflictCount.incrementAndGet();
            }
        });

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(conflictCount.get()).isEqualTo(ATTEMPTS - 1);
        assertThat(parkingSessionRepository.countActiveSessions()).isEqualTo(1);
    }

    @Test
    void concurrentEntryOfSamePlateToDifferentSpotsOnlyAllowsOne() throws InterruptedException {
        AtomicInteger successCount = new AtomicInteger();
        AtomicInteger conflictCount = new AtomicInteger();

        runConcurrently(CAPACITY, attempt -> {
            try {
                parkingService.enterGarage("SAME-PLATE", attempt + 1);
                successCount.incrementAndGet();
            } catch (AlreadyParkedException e) {
                conflictCount.incrementAndGet();
            }
        });

        assertThat(successCount.get()).isEqualTo(1);
        assertThat(conflictCount.get()).isEqualTo(CAPACITY - 1);
        assertThat(parkingSessionRepository.countActiveSessions()).isEqualTo(1);
    }

    @Test
    void concurrentExitOfSamePlateOnlyBillsOnce() throws InterruptedException {
        parkingService.enterGarage("EXIT-RACE", 1);

        AtomicInteger receiptCount = new AtomicInteger();

        runConcurrently(attempt -> {
            try {
                parkingService.exitGarage("EXIT-RACE");
                receiptCount.incrementAndGet();
            } catch (RuntimeException e) {
                // losers get SessionNotFoundException
            }
        });

        assertThat(receiptCount.get()).isEqualTo(1);
        assertThat(parkingSessionRepository.findAll())
                .singleElement()
                .satisfies(session -> assertThat(session.getPriceCents()).isEqualTo(50L));
    }

    @Test
    void concurrentForcedExitsOfTheSameParkingOnlyBillOnce() throws InterruptedException {
        long id = parkingService.enterGarage("FORCE-RACE", 1).getId();

        AtomicInteger receiptCount = new AtomicInteger();

        runConcurrently(attempt -> {
            try {
                parkingService.forceExit(id);
                receiptCount.incrementAndGet();
            } catch (RuntimeException e) {
                // losers get SessionNotFoundException
            }
        });

        assertThat(receiptCount.get()).isEqualTo(1);
        assertThat(parkingSessionRepository.findAll())
                .singleElement()
                .satisfies(session -> assertThat(session.getPriceCents()).isEqualTo(50L));
    }

    private void runConcurrently(IntConsumer attemptAction) throws InterruptedException {
        runConcurrently(ATTEMPTS, attemptAction);
    }

    private void runConcurrently(int threads, IntConsumer attemptAction) throws InterruptedException {
        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(threads);

        List<Integer> attempts = java.util.stream.IntStream.range(0, threads).boxed().toList();
        for (int attempt : attempts) {
            executor.submit(() -> {
                try {
                    startLatch.await();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
                attemptAction.accept(attempt);
            });
        }

        startLatch.countDown();
        executor.shutdown();
        assertThat(executor.awaitTermination(10, TimeUnit.SECONDS)).isTrue();
    }
}
