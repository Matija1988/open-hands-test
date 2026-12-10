package com.example.christmas.card;

import com.example.christmas.card.dto.CardDetail;
import com.example.christmas.card.dto.CardSummary;
import com.example.christmas.card.dto.CreateCardRequest;
import com.example.christmas.card.dto.CreatedCardResponse;
import com.example.christmas.card.dto.RotatedCodeResponse;
import com.example.christmas.card.dto.SharedCardResponse;
import com.example.christmas.mail.CardEmail;
import com.example.christmas.mail.EmailDelivery;
import com.example.christmas.mail.MailSender;
import com.example.christmas.security.AccessAttemptLimiter;
import com.example.christmas.security.RequestRateLimiter;
import com.example.christmas.user.Emails;
import com.example.christmas.user.User;
import com.example.christmas.web.ApiException;
import com.example.christmas.web.Urls;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CardService {

    private static final SecureRandom RANDOM = new SecureRandom();
    /** No 0/O or 1/I so codes survive being read over the phone or written by hand. */
    private static final String CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;

    private final CardRepository cards;
    private final PasswordEncoder passwordEncoder;
    private final AccessAttemptLimiter limiter;
    private final RequestRateLimiter createLimiter;
    private final MailSender mailSender;
    private final String shareBaseUrl;

    public CardService(CardRepository cards, PasswordEncoder passwordEncoder,
                       @Qualifier("cardCodeLimiter") AccessAttemptLimiter limiter,
                       @Qualifier("cardCreateLimiter") RequestRateLimiter createLimiter,
                       MailSender mailSender,
                       @Value("${app.share.base-url}") String shareBaseUrl) {
        this.cards = cards;
        this.passwordEncoder = passwordEncoder;
        this.limiter = limiter;
        this.createLimiter = createLimiter;
        this.mailSender = mailSender;
        this.shareBaseUrl = Urls.stripTrailingSlashes(shareBaseUrl);
    }

    public CreatedCardResponse create(User sender, CreateCardRequest request) {
        if (!createLimiter.tryAcquire(String.valueOf(sender.getId()))) {
            throw ApiException.tooManyRequests(
                    "You have sealed a lot of cards in the last few minutes. Please try again shortly.");
        }
        String accessCode = generateCode();
        Card card = cards.save(new Card(
                sender,
                request.recipientName().trim(),
                Emails.normalize(request.recipientEmail()),
                request.message().trim(),
                request.template(),
                request.language(),
                request.font(),
                generateShareToken(),
                passwordEncoder.encode(normalizeCode(accessCode))));

        // Deliberately outside a transaction: the card is already committed, so a slow provider
        // cannot hold a database connection or roll back a card the sender has written.
        EmailDelivery delivery = mailSender.send(new CardEmail(card.getId(), card.getRecipientName(),
                card.getRecipientEmail(), sender.getDisplayName(), shareUrl(card), formatCode(accessCode),
                card.getLanguage()));

        return new CreatedCardResponse(card.getId(), card.getRecipientName(), card.getRecipientEmail(),
                card.getMessage(), shareUrl(card), formatCode(accessCode), card.getCreatedAt(), delivery,
                card.getTemplate(), card.getLanguage(), card.getFont());
    }

    @Transactional(readOnly = true)
    public List<CardSummary> listFor(User sender) {
        return cards.findBySenderIdOrderByCreatedAtDesc(sender.getId()).stream()
                .map(card -> new CardSummary(card.getId(), card.getRecipientName(), card.getRecipientEmail(),
                        shareUrl(card), card.getCreatedAt(), card.getOpenedAt(), card.getOpenCount(),
                        card.getTemplate(), card.getLanguage(), card.getFont()))
                .toList();
    }

    @Transactional(readOnly = true)
    public CardDetail getOwned(User sender, Long id) {
        Card card = findOwned(sender, id);
        return new CardDetail(card.getId(), card.getRecipientName(), card.getRecipientEmail(), card.getMessage(),
                shareUrl(card), card.getCreatedAt(), card.getOpenedAt(), card.getOpenCount(), card.getTemplate(),
                card.getLanguage(), card.getFont());
    }

    @Transactional
    public RotatedCodeResponse rotateCode(User sender, Long id) {
        Card card = findOwned(sender, id);
        String accessCode = generateCode();
        card.replaceAccessCode(passwordEncoder.encode(normalizeCode(accessCode)));
        limiter.reset(card.getShareToken());
        return new RotatedCodeResponse(formatCode(accessCode));
    }

    @Transactional
    public SharedCardResponse open(String shareToken, String accessCode) {
        if (limiter.isBlocked(shareToken)) {
            throw ApiException.tooManyRequests("Too many incorrect attempts. Please try again later.");
        }

        Card card = cards.findByShareToken(shareToken)
                .orElseThrow(() -> ApiException.notFound("This card could not be found"));

        if (!passwordEncoder.matches(normalizeCode(accessCode), card.getAccessCodeHash())) {
            limiter.recordFailure(shareToken);
            throw ApiException.unauthorized("That access code does not match this card");
        }

        limiter.reset(shareToken);
        cards.recordOpen(card.getId(), Instant.now());
        Card opened = cards.findById(card.getId())
                .orElseThrow(() -> ApiException.notFound("This card could not be found"));
        return new SharedCardResponse(opened.getRecipientName(), opened.getSender().getDisplayName(),
                opened.getMessage(), opened.getCreatedAt(), opened.getOpenedAt(), opened.getOpenCount(),
                opened.getTemplate(), opened.getLanguage(), opened.getFont());
    }

    private Card findOwned(User sender, Long id) {
        return cards.findByIdAndSenderId(id, sender.getId())
                .orElseThrow(() -> ApiException.notFound("Card not found"));
    }

    private String shareUrl(Card card) {
        return "%s/%s".formatted(shareBaseUrl, card.getShareToken());
    }

    private static String generateShareToken() {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String generateCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_ALPHABET.charAt(RANDOM.nextInt(CODE_ALPHABET.length())));
        }
        return code.toString();
    }

    /** Accepts codes typed with spaces, dashes or lower case. */
    private static String normalizeCode(String code) {
        return code.replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
    }

    private static String formatCode(String code) {
        return code.substring(0, 4) + "-" + code.substring(4);
    }
}
