package com.example.christmas.mail;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.christmas.card.CardLanguage;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class CardEmailContentTest {

    private static final MailProperties PROPERTIES = new MailProperties(true, "key",
            "https://app.lettr.com/api", "cards@northpole.test", "Evergreen & Ink", Duration.ofSeconds(5));

    @Test
    void englishCopyIsUnchanged() {
        LettrEmailRequest request = CardEmailContent.request(PROPERTIES, email(CardLanguage.EN));

        assertThat(request.subject()).isEqualTo("Santa sent you a Christmas card");
        assertThat(request.html()).contains("Open your card", "Access code", "ABCD-EFGH");
        assertThat(request.text()).contains("Open it here: http://localhost:5173/card/token-abc");
    }

    @Test
    void croatianCopyIsUsedForCroatianCards() {
        LettrEmailRequest request = CardEmailContent.request(PROPERTIES, email(CardLanguage.HR));

        assertThat(request.subject()).isEqualTo("Božićna čestitka od Santa");
        assertThat(request.html()).contains("Otvori čestitku", "Pristupni kod", "Pozdrav Rudolph");
        assertThat(request.text()).contains("Pristupni kod: ABCD-EFGH");
    }

    @Test
    void germanCopyIsUsedForGermanCards() {
        LettrEmailRequest request = CardEmailContent.request(PROPERTIES, email(CardLanguage.DE));

        assertThat(request.subject()).isEqualTo("Santa hat Ihnen eine Weihnachtskarte geschickt");
        assertThat(request.html()).contains("Karte öffnen", "Zugangscode", "Hallo Rudolph");
        assertThat(request.text()).contains("Zugangscode: ABCD-EFGH");
    }

    @Test
    void namesAreEscapedInHtmlButNotInPlainText() {
        var email = new CardEmail(9L, "<b>Rudolph</b>", "rudolph@example.test", "Santa & Co",
                "http://localhost:5173/card/token-abc", "ABCD-EFGH", CardLanguage.EN);

        LettrEmailRequest request = CardEmailContent.request(PROPERTIES, email);

        assertThat(request.html()).contains("Santa &amp; Co", "&lt;b&gt;Rudolph&lt;/b&gt;")
                .doesNotContain("<b>Rudolph</b>");
        assertThat(request.text()).contains("Santa & Co");
    }

    @Test
    void theCardMessageNeverReachesTheEmail() {
        LettrEmailRequest request = CardEmailContent.request(PROPERTIES, email(CardLanguage.EN));

        assertThat(request.html()).doesNotContain("fruitcake");
        assertThat(request.text()).doesNotContain("fruitcake");
    }

    private static CardEmail email(CardLanguage language) {
        return new CardEmail(7L, "Rudolph", "rudolph@example.test", "Santa",
                "http://localhost:5173/card/token-abc", "ABCD-EFGH", language);
    }
}
