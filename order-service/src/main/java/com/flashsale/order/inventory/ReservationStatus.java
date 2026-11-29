package com.flashsale.order.inventory;

public enum ReservationStatus {
    RESERVED,    // stock is held for an unpaid order
    CONFIRMED,   // payment done, stock is sold
    RELEASED     // stock was given back
}
