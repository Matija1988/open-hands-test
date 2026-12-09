package com.example.christmas.mail;

import java.util.Map;
import org.springframework.web.util.HtmlUtils;

/** Renders the invitation. The message body stays out of the email so the card remains sealed. */
final class CardEmailContent {

    private static final String HTML = """
            <div style="font-family:Georgia,serif;background:#0f2d24;padding:32px;color:#f6f3e7">
              <div style="max-width:520px;margin:0 auto;background:#14493a;border-radius:16px;padding:32px">
                <p style="letter-spacing:.18em;text-transform:uppercase;font-size:12px;color:#9fd6bb;margin:0 0 8px">%s</p>
                <h1 style="font-size:26px;margin:0 0 16px;color:#fff">%s</h1>
                <p style="line-height:1.6;margin:0 0 24px">%s</p>
                <p style="margin:0 0 28px">
                  <a href="{url}" style="background:#c8352f;color:#fff;text-decoration:none;padding:14px 22px;border-radius:999px;display:inline-block">%s</a>
                </p>
                <p style="margin:0 0 6px;font-size:13px;color:#9fd6bb">%s</p>
                <p style="margin:0 0 24px;font-family:monospace;font-size:24px;letter-spacing:.12em;color:#fff">{code}</p>
                <p style="margin:0;font-size:12px;color:#9fd6bb">%s</p>
              </div>
              <p style="max-width:520px;margin:16px auto 0;font-size:12px;color:#9fd6bb">%s</p>
            </div>
            """;

    private CardEmailContent() {
    }

    static LettrEmailRequest request(MailProperties properties, CardEmail email) {
        CardEmailCopy copy = CardEmailCopy.forLanguage(email.language());

        String html = fill(HTML.formatted(copy.eyebrow(), copy.heading(), copy.greeting(),
                copy.button(), copy.codeLabel(), copy.fallback(), copy.footer()), escaped(email));
        String text = fill(copy.text(), raw(email));
        String subject = fill(copy.subject(), raw(email));

        return new LettrEmailRequest(properties.from(), properties.fromName(),
                java.util.List.of(email.recipientEmail()), subject, html, text);
    }

    private static Map<String, String> raw(CardEmail email) {
        return Map.of("sender", email.senderName(), "recipient", email.recipientName(),
                "url", email.shareUrl(), "code", email.accessCode());
    }

    /** Values land inside HTML, so they are escaped; the copy around them is ours and is not. */
    private static Map<String, String> escaped(CardEmail email) {
        return raw(email).entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(Map.Entry::getKey,
                        entry -> HtmlUtils.htmlEscape(entry.getValue())));
    }

    private static String fill(String template, Map<String, String> values) {
        String result = template;
        for (Map.Entry<String, String> value : values.entrySet()) {
            result = result.replace("{" + value.getKey() + "}", value.getValue());
        }
        return result;
    }
}
