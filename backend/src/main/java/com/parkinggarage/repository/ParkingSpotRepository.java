package com.parkinggarage.repository;

import com.parkinggarage.domain.ParkingSpot;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Holds no locking of its own: double-booking a spot is prevented by the
 * {@link com.parkinggarage.domain.ParkingSession#UK_ACTIVE_SPOT_NUMBER} unique constraint, which
 * also holds across multiple application instances.
 */
public interface ParkingSpotRepository extends JpaRepository<ParkingSpot, Integer> {
}
