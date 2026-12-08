package com.example.christmas.mail;

import java.util.List;
import org.springframework.web.util.HtmlUtils;

/** Renders the invitation. The message body stays out of the email so the card remains sealed. */
final class CardEmailContent {

    private CardEmailContent() {
    }

    static LettrEmailRequest request(MailProperties properties, CardEmail email) {
        String sender = escape(email.senderName());
        String recipient = escape(email.recipientName());
        String url = escape(email.shareUrl());
        String code = escape(email.accessCode());

        String html = """
                <div style="font-family:Georgia,serif;background:#0f2d24;padding:32px;color:#f6f3e7">
                  <div style="max-width:520px;margin:0 auto;background:#14493a;border-radius:16px;padding:32px">
                    <p style="letter-spacing:.18em;text-transform:uppercase;font-size:12px;color:#9fd6bb;margin:0 0 8px">A Christmas card</p>
                    <h1 style="font-size:26px;margin:0 0 16px;color:#fff">%s sent you a card</h1>
                    <p style="line-height:1.6;margin:0 0 24px">Hello %s, there is a card waiting for you. It stays sealed until you enter the code below.</p>
                    <p style="margin:0 0 28px">
                      <a href="%s" style="background:#c8352f;color:#fff;text-decoration:none;padding:14px 22px;border-radius:999px;display:inline-block">Open your card</a>
                    </p>
                    <p style="margin:0 0 6px;font-size:13px;color:#9fd6bb">Access code</p>
                    <p style="margin:0 0 24px;font-family:monospace;font-size:24px;letter-spacing:.12em;color:#fff">%s</p>
                    <p style="margin:0;font-size:12px;color:#9fd6bb">If the button does not work, paste this link into your browser: %s</p>
                  </div>
                  <p style="max-width:520px;margin:16px auto 0;font-size:12px;color:#9fd6bb">You received this because someone sent you a card. The sender chose this address.</p>
                </div>
                """.formatted(sender, recipient, url, code, url);

        String text = """
                %s sent you a Christmas card.

                Open it here: %s
                Access code: %s

                The card stays sealed until you enter the code.
                """.formatted(email.senderName(), email.shareUrl(), email.accessCode());

        return new LettrEmailRequest(properties.from(), properties.fromName(),
                List.of(email.recipientEmail()),
                "%s sent you a Christmas card".formatted(email.senderName()),
                html, text);
    }

    private static String escape(String value) {
        return HtmlUtils.htmlEscape(value);
    }
}
