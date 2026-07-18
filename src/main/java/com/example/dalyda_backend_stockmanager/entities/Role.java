package com.example.dalyda_backend_stockmanager.entities;

/** User roles controlling access to endpoints — SUPER_ADMIN has full access, ADMIN has elevated access, USER has basic access. */
public enum Role {
    SUPER_ADMIN,
    ADMIN,
    USER
}
