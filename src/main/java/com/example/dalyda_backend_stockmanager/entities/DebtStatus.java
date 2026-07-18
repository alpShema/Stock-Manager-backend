package com.example.dalyda_backend_stockmanager.entities;

/** Tracks how far along a debt repayment is. PENDING = nothing paid yet; PARTIALLY_PAID = some payments made; PAID = fully settled. */
public enum DebtStatus {
    PENDING,
    PARTIALLY_PAID,
    PAID
}
