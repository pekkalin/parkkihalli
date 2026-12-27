package com.parkinggarage.service.exception;

public class SpotNotFoundException extends RuntimeException {

    public SpotNotFoundException(int spotNumber) {
        super("Paikkaa " + spotNumber + " ei ole olemassa");
    }
}
