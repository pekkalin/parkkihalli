package com.parkinggarage.web;

/** The single error body shape the whole API answers with. */
public record ApiError(String error, String message) {
}
