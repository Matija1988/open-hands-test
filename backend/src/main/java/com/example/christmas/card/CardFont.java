package com.example.christmas.card;

/**
 * Typeface for the card's text. Stored by name, so the list can grow without touching existing
 * rows; the browser maps each name to a self-hosted face and never to a sender-supplied string.
 */
public enum CardFont {
    ELEGANT,
    SCRIPT,
    FESTIVE,
    HANDWRITTEN
}
