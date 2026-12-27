package com.parkinggarage.service.exception;

public class SessionNotFoundException extends RuntimeException {

    public SessionNotFoundException(String licensePlate) {
        super("Aktiivista pysäköintiä ei löytynyt rekisterinumerolle " + licensePlate);
    }

    public SessionNotFoundException(long sessionId) {
        super("Aktiivista pysäköintiä ei löytynyt tunnisteella " + sessionId);
    }
}
