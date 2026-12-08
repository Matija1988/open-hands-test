package com.example.christmas.mail;

/** Outcome of an attempt to mail a card, surfaced to the sender so they can share it manually. */
public enum EmailDelivery {
    SENT,
    FAILED,
    DISABLED
}
