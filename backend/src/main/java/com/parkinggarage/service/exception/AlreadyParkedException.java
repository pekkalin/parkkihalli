package com.parkinggarage.service.exception;

public class AlreadyParkedException extends RuntimeException {

    public AlreadyParkedException(String licensePlate) {
        super("Rekisterinumero " + licensePlate + " on jo pysäköitynä hallissa");
    }
}
