package com.example.christmas.mail;

import com.example.christmas.card.CardLanguage;

/**
 * Email wording per card language. Placeholders ({sender}, {recipient}, {url}, {code}) are filled
 * by {@link CardEmailContent}; the copy itself is trusted, so only the values are escaped.
 */
record CardEmailCopy(
        String subject,
        String eyebrow,
        String heading,
        String greeting,
        String button,
        String codeLabel,
        String fallback,
        String footer,
        String text) {

    private static final CardEmailCopy ENGLISH = new CardEmailCopy(
            "{sender} sent you a Christmas card",
            "A Christmas card",
            "{sender} sent you a card",
            "Hello {recipient}, there is a card waiting for you. It stays sealed until you enter the code below.",
            "Open your card",
            "Access code",
            "If the button does not work, paste this link into your browser: {url}",
            "You received this because someone sent you a card. The sender chose this address.",
            """
            {sender} sent you a Christmas card.

            Open it here: {url}
            Access code: {code}

            The card stays sealed until you enter the code.
            """);

    private static final CardEmailCopy CROATIAN = new CardEmailCopy(
            "Božićna čestitka od {sender}",
            "Božićna čestitka",
            "Čestitka od {sender}",
            "Pozdrav {recipient}, čeka vas čestitka. Ostaje zapečaćena dok ne unesete kod ispod.",
            "Otvori čestitku",
            "Pristupni kod",
            "Ako gumb ne radi, zalijepite ovu poveznicu u preglednik: {url}",
            "Ovu poruku ste primili jer vam je netko poslao čestitku. Pošiljatelj je odabrao ovu adresu.",
            """
            Božićna čestitka od {sender}.

            Otvorite je ovdje: {url}
            Pristupni kod: {code}

            Čestitka ostaje zapečaćena dok ne unesete kod.
            """);

    private static final CardEmailCopy GERMAN = new CardEmailCopy(
            "{sender} hat Ihnen eine Weihnachtskarte geschickt",
            "Eine Weihnachtskarte",
            "{sender} hat Ihnen eine Karte geschickt",
            "Hallo {recipient}, eine Karte wartet auf Sie. Sie bleibt versiegelt, bis Sie den Code unten eingeben.",
            "Karte öffnen",
            "Zugangscode",
            "Falls die Schaltfläche nicht funktioniert, kopieren Sie diesen Link in Ihren Browser: {url}",
            "Sie erhalten diese Nachricht, weil Ihnen jemand eine Karte geschickt hat. Der Absender hat diese Adresse gewählt.",
            """
            {sender} hat Ihnen eine Weihnachtskarte geschickt.

            Hier öffnen: {url}
            Zugangscode: {code}

            Die Karte bleibt versiegelt, bis Sie den Code eingeben.
            """);

    static CardEmailCopy forLanguage(CardLanguage language) {
        return switch (language) {
            case HR -> CROATIAN;
            case DE -> GERMAN;
            case EN -> ENGLISH;
        };
    }
}
