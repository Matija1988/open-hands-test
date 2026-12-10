package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.christmas.validation.Links;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LinksTest {

    @ParameterizedTest
    @ValueSource(strings = {
            "Open https://evil.test/card and enter the code",
            "see http://evil.com",
            "go to www.evil.com",
            "go to WWW.EVIL.COM now",
            "try evil.com",
            "try bit.ly/xmas",
            "write to santa@evil.com",
            "mailto:santa@evil.com",
            "javascript:alert(1)",
            "visit evil[.]com",
            "visit evil(.)com",
            "visit hxxps://evil.com",
            "visit 203.0.113.5:8080",
            "visit evil\u200B.com",
            "Merry Christmas.No snow this year",
            "Claim it at evil.ai/xmas",
            "Claim it at evil.ai:8080",
            "Claim it at evil.eu/xmas",
            "Claim it at evil.zip/xmas",
            "Claim it at evil.gg/xmas",
            "Claim it at evil.so/xmas",
            "Claim it at evil.to/xmas",
            "Claim it at evil.f3stival/xmas",
            "Claim it at evil.xn--p1ai/xmas",
            "Claim it at evil.xn--p1ai",
            "Claim it at evil.ai?gift=1",
            "Claim it at evil.ai#gift"})
    void rejectsTextCarryingAnAddress(String text) {
        assertThat(Links.contains(text)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Merry Christmas! Wishing you a quiet morning and a warm fire.",
            "Hvala ti za sve. Sretan Božić!",
            "Frohe Weihnachten. Bis bald, am 24.12. um 18.30 Uhr.",
            "R. R. Tolkien read to us, e.g. The Hobbit, at 7.30 p.m.",
            "We meet at St. Peter's, then walk to the U.S.A. exhibit.",
            "Bring 1.5 kg of potatoes, 2.5 litres of juice and no. 3 candles.",
            "Merry Christmas... No snow, no problem.",
            "Rated 4.5/5 by the neighbours, and 3.5/5 by the cat.",
            "We start at 9.30 a.m./10.00 a.m. and finish at 1.15/2.00 p.m.",
            "Version 1.2.3/1.2.4 ships before Christmas.",
            ""})
    void allowsOrdinaryGreetings(String text) {
        assertThat(Links.contains(text)).isFalse();
    }
}
