package com.parkinggarage.service.exception;

public class SpotOccupiedException extends RuntimeException {

    public SpotOccupiedException(int spotNumber) {
        super("Paikka " + spotNumber + " on jo varattu");
    }
}
