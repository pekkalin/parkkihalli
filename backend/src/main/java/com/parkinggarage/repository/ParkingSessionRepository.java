package com.parkinggarage.repository;

import com.parkinggarage.domain.ParkingSession;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ParkingSessionRepository extends JpaRepository<ParkingSession, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<ParkingSession> findByActiveLicensePlate(String activeLicensePlate);

    boolean existsByActiveLicensePlate(String activeLicensePlate);

    boolean existsByActiveSpotNumber(Integer activeSpotNumber);

    @Query("select count(s) from ParkingSession s where s.activeSpotNumber is not null")
    long countActiveSessions();

    @Query("select s from ParkingSession s where s.activeSpotNumber is not null order by s.spotNumber")
    List<ParkingSession> findActiveSessions();

    /**
     * Same pessimistic lock as the exit gate uses: two administrators acting on one parking
     * at the same moment would otherwise both read it as active.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ParkingSession s where s.id = :id")
    Optional<ParkingSession> findByIdForUpdate(@Param("id") long id);
}
