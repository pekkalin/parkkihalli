package com.parkinggarage.service;

import com.parkinggarage.domain.ParkingSession;
import com.parkinggarage.repository.ParkingSessionRepository;
import com.parkinggarage.repository.ParkingSpotRepository;
import com.parkinggarage.service.exception.AlreadyParkedException;
import com.parkinggarage.service.exception.SessionNotFoundException;
import com.parkinggarage.service.exception.SpotNotFoundException;
import com.parkinggarage.service.exception.SpotOccupiedException;
import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ParkingService {

    private static final Logger log = LoggerFactory.getLogger(ParkingService.class);

    private final ParkingSessionRepository repository;
    private final ParkingSpotRepository parkingSpotRepository;
    private final PricingService pricingService;

    public ParkingService(
            ParkingSessionRepository repository,
            ParkingSpotRepository parkingSpotRepository,
            PricingService pricingService) {
        this.repository = repository;
        this.parkingSpotRepository = parkingSpotRepository;
        this.pricingService = pricingService;
    }

    @Transactional(readOnly = true)
    public GarageStatus getStatus() {
        long capacity = parkingSpotRepository.count();
        long occupied = repository.countActiveSessions();
        return new GarageStatus(capacity, occupied, occupied >= capacity);
    }

    @Transactional(readOnly = true)
    public List<SpotStatus> getSpotStatuses() {
        Set<Integer> occupiedSpots = repository.findActiveSessions().stream()
                .map(ParkingSession::getSpotNumber)
                .collect(Collectors.toSet());

        return parkingSpotRepository.findAll(Sort.by("spotNumber")).stream()
                .map(spot -> new SpotStatus(spot.getSpotNumber(), !occupiedSpots.contains(spot.getSpotNumber())))
                .toList();
    }

    @Transactional
    public ParkingSession enterGarage(String rawLicensePlate, int spotNumber) {
        String licensePlate = normalizeLicensePlate(rawLicensePlate);
        if (!parkingSpotRepository.existsById(spotNumber)) {
            throw new SpotNotFoundException(spotNumber);
        }
        if (repository.existsByActiveSpotNumber(spotNumber)) {
            throw new SpotOccupiedException(spotNumber);
        }
        if (repository.existsByActiveLicensePlate(licensePlate)) {
            throw new AlreadyParkedException(licensePlate);
        }

        ParkingSession session = new ParkingSession(licensePlate, spotNumber, Instant.now());
        try {
            return repository.saveAndFlush(session);
        } catch (DataIntegrityViolationException ex) {
            throw translateConstraintViolation(ex, licensePlate, spotNumber);
        }
    }

    @Transactional
    public ParkingSession exitGarage(String rawLicensePlate) {
        String licensePlate = normalizeLicensePlate(rawLicensePlate);
        ParkingSession session = repository.findByActiveLicensePlate(licensePlate)
                .orElseThrow(() -> new SessionNotFoundException(licensePlate));

        Instant exitTime = Instant.now();
        long priceCents = pricingService.calculatePriceCents(elapsedSince(session.getEntryTime(), exitTime));
        session.completeWith(exitTime, priceCents);

        return session;
    }

    @Transactional(readOnly = true)
    public List<ActiveParking> getActiveParkings() {
        Instant now = Instant.now();
        return repository.findActiveSessions().stream()
                .map(session -> toActiveParking(session, now))
                .toList();
    }

    /** Ends a parking on the administrator's behalf, for a car that left without checking out. */
    @Transactional
    public ParkingSession forceExit(long sessionId) {
        ParkingSession session = activeSessionById(sessionId);
        Instant exitTime = Instant.now();
        long priceCents = pricingService.calculatePriceCents(elapsedSince(session.getEntryTime(), exitTime));
        session.completeWith(exitTime, priceCents);
        return session;
    }

    @Transactional
    public ActiveParking changeLicensePlate(long sessionId, String rawLicensePlate) {
        String licensePlate = normalizeLicensePlate(rawLicensePlate);
        ParkingSession session = activeSessionById(sessionId);
        session.changeLicensePlateTo(licensePlate);
        try {
            return toActiveParking(repository.saveAndFlush(session), Instant.now());
        } catch (DataIntegrityViolationException ex) {
            throw translateConstraintViolation(ex, licensePlate, session.getSpotNumber());
        }
    }

    /** Removes a parking that should never have been recorded, freeing the spot again. */
    @Transactional
    public void cancelSession(long sessionId) {
        repository.delete(activeSessionById(sessionId));
    }

    private ParkingSession activeSessionById(long sessionId) {
        return repository.findByIdForUpdate(sessionId)
                .filter(session -> session.getExitTime() == null)
                .orElseThrow(() -> new SessionNotFoundException(sessionId));
    }

    private ActiveParking toActiveParking(ParkingSession session, Instant now) {
        Duration parked = elapsedSince(session.getEntryTime(), now);
        return new ActiveParking(
                session.getId(),
                session.getSpotNumber(),
                session.getLicensePlate(),
                session.getEntryTime(),
                parked,
                pricingService.calculatePriceCents(parked));
    }

    /**
     * {@link Instant#now()} is not monotonic: a clock correction between entry and exit can
     * put the exit before the entry. That is an environmental fact rather than a programming
     * error, and it must not keep a driver inside the garage, so the elapsed time is floored
     * at zero and the minimum charge of one started block applies.
     */
    private static Duration elapsedSince(Instant entryTime, Instant now) {
        Duration elapsed = Duration.between(entryTime, now);
        if (elapsed.isNegative()) {
            log.warn("Entry time {} is after the current time {}; the clock has moved backwards",
                    entryTime, now);
            return Duration.ZERO;
        }
        return elapsed;
    }

    private static String normalizeLicensePlate(String licensePlate) {
        return licensePlate.trim().toUpperCase(Locale.ROOT);
    }

    private RuntimeException translateConstraintViolation(
            DataIntegrityViolationException ex, String licensePlate, int spotNumber) {
        String constraint = constraintNameOf(ex);
        if (matches(constraint, ParkingSession.UK_ACTIVE_SPOT_NUMBER)) {
            return new SpotOccupiedException(spotNumber);
        }
        if (matches(constraint, ParkingSession.UK_ACTIVE_LICENSE_PLATE)) {
            return new AlreadyParkedException(licensePlate);
        }
        return ex;
    }

    private static String constraintNameOf(DataIntegrityViolationException ex) {
        Throwable cause = ex.getCause();
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation) {
                return violation.getConstraintName();
            }
            cause = cause.getCause();
        }
        return null;
    }
    
    private static boolean matches(String constraintName, String expected) {
        if (constraintName == null) {
            return false;
        }
        String normalized = constraintName.toUpperCase(Locale.ROOT);
        return normalized.contains(expected.toUpperCase(Locale.ROOT));
    }

    public record GarageStatus(long capacity, long occupied, boolean isFull) {
    }

    public record SpotStatus(int spotNumber, boolean free) {
    }

    public record ActiveParking(
            long id,
            int spotNumber,
            String licensePlate,
            Instant entryTime,
            Duration parkedFor,
            long runningPriceCents) {
    }
}
