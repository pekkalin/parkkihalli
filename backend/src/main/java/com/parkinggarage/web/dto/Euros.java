package com.parkinggarage.web.dto;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Cents are the domain's unit; euros exist only at the edge, for display. */
final class Euros {

    private Euros() {
    }

    static BigDecimal fromCents(long cents) {
        return BigDecimal.valueOf(cents).divide(BigDecimal.valueOf(100), 2, RoundingMode.UNNECESSARY);
    }
}
