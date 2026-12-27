package com.parkinggarage.service;

import com.parkinggarage.domain.ParkingSession;
import com.parkinggarage.repository.ParkingSessionRepository;
import com.parkinggarage.repository.ParkingSpotRepository;
import com.parkinggarage.service.exception.AlreadyParkedException;
import com.parkinggarage.service.exception.SessionNotFoundException;
import com.parkinggarage.service.exception.SpotNotFoundException;
import com.parkinggarage.service.exception.SpotOccupiedException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParkingServiceTest {

    @Mock
    private ParkingSessionRepository repository;

    @Mock
    private ParkingSpotRepository parkingSpotRepository;

    private ParkingService parkingService;

    @BeforeEach
    void setUp() {
        parkingService = new ParkingService(
                repository, parkingSpotRepository, new PricingService(3, 50, 30, 10));
    }

    @Test
    void enterGarageRejectsUnknownSpotNumber() {
        when(parkingSpotRepository.existsById(6)).thenReturn(false);

        assertThatThrownBy(() -> parkingService.enterGarage("ABC-123", 6))
                .isInstanceOf(SpotNotFoundException.class);
    }

    @Test
    void enterGarageRejectsOccupiedSpot() {
        when(parkingSpotRepository.existsById(2)).thenReturn(true);
        when(repository.existsByActiveSpotNumber(2)).thenReturn(true);

        assertThatThrownBy(() -> parkingService.enterGarage("ABC-123", 2))
                .isInstanceOf(SpotOccupiedException.class);
    }

    @Test
    void enterGarageRejectsAlreadyParkedLicensePlate() {
        when(parkingSpotRepository.existsById(3)).thenReturn(true);
        when(repository.existsByActiveSpotNumber(3)).thenReturn(false);
        when(repository.existsByActiveLicensePlate("ABC-123")).thenReturn(true);

        assertThatThrownBy(() -> parkingService.enterGarage("ABC-123", 3))
                .isInstanceOf(AlreadyParkedException.class);
    }

    @Test
    void enterGarageSavesSessionWhenValid() {
        when(parkingSpotRepository.existsById(1)).thenReturn(true);
        when(repository.existsByActiveSpotNumber(1)).thenReturn(false);
        when(repository.existsByActiveLicensePlate("ABC-123")).thenReturn(false);
        when(repository.saveAndFlush(any(ParkingSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ParkingSession result = parkingService.enterGarage("ABC-123", 1);

        assertThat(result.getLicensePlate()).isEqualTo("ABC-123");
        assertThat(result.getSpotNumber()).isEqualTo(1);
    }

    @Test
    void enterGarageNormalizesLicensePlateBeforeCheckingAndSaving() {
        when(parkingSpotRepository.existsById(1)).thenReturn(true);
        when(repository.existsByActiveSpotNumber(1)).thenReturn(false);
        when(repository.existsByActiveLicensePlate("ABC-123")).thenReturn(false);
        when(repository.saveAndFlush(any(ParkingSession.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ParkingSession result = parkingService.enterGarage("  abc-123 ", 1);

        assertThat(result.getLicensePlate()).isEqualTo("ABC-123");
    }

    @Test
    void exitGarageNormalizesLicensePlateBeforeLookup() {
        ParkingSession session = new ParkingSession("ABC-123", 1, Instant.now().minusSeconds(60));
        when(repository.findByActiveLicensePlate("ABC-123")).thenReturn(Optional.of(session));

        assertThat(parkingService.exitGarage(" abc-123 ")).isSameAs(session);
    }

    @Test
    void exitGarageThrowsWhenNoActiveSession() {
        when(repository.findByActiveLicensePlate("ABC-123")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> parkingService.exitGarage("ABC-123"))
                .isInstanceOf(SessionNotFoundException.class);
    }

    @Test
    void exitGarageComputesPriceAndRelaysOnDirtyChecking() {
        ParkingSession session = new ParkingSession("ABC-123", 1, Instant.now().minusSeconds(60));
        when(repository.findByActiveLicensePlate("ABC-123")).thenReturn(Optional.of(session));

        ParkingSession result = parkingService.exitGarage("ABC-123");

        assertThat(result.getExitTime()).isNotNull();
        assertThat(result.getPriceCents()).isEqualTo(50L);
        verify(repository, never()).save(any(ParkingSession.class));
    }

    @Test
    void aBackwardsClockStepStillLetsTheCarOutAtTheMinimumCharge() {
        // the clock moved back after the car drove in, so "now" is before the entry time
        ParkingSession session = new ParkingSession("ABC-123", 1, Instant.now().plusSeconds(120));
        when(repository.findByActiveLicensePlate("ABC-123")).thenReturn(Optional.of(session));

        ParkingSession result = parkingService.exitGarage("ABC-123");

        assertThat(result.getExitTime()).isNotNull();
        assertThat(result.getPriceCents()).isEqualTo(50L);
    }

    @Test
    void getStatusReadsCapacityFromSpotTableNotFromConfiguration() {
        when(parkingSpotRepository.count()).thenReturn(5L);
        when(repository.countActiveSessions()).thenReturn(5L);

        ParkingService.GarageStatus status = parkingService.getStatus();

        assertThat(status.capacity()).isEqualTo(5);
        assertThat(status.isFull()).isTrue();
    }
}
