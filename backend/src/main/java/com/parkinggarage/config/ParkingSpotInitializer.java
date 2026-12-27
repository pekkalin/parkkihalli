package com.parkinggarage.config;

import com.parkinggarage.domain.ParkingSpot;
import com.parkinggarage.repository.ParkingSpotRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class ParkingSpotInitializer implements ApplicationRunner {

    private final ParkingSpotRepository parkingSpotRepository;
    private final int capacity;

    public ParkingSpotInitializer(
            ParkingSpotRepository parkingSpotRepository,
            @Value("${parking.capacity}") int capacity) {
        this.parkingSpotRepository = parkingSpotRepository;
        this.capacity = capacity;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        for (int spotNumber = 1; spotNumber <= capacity; spotNumber++) {
            if (!parkingSpotRepository.existsById(spotNumber)) {
                parkingSpotRepository.save(new ParkingSpot(spotNumber));
            }
        }
    }
}
