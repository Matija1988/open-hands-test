package com.example.christmas.card;

import com.example.christmas.user.User;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "card", indexes = @Index(name = "idx_card_share_token", columnList = "shareToken", unique = true))
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @Column(nullable = false, length = 80)
    private String recipientName;

    @Column(nullable = false, length = 254)
    private String recipientEmail;

    @Column(nullable = false, length = 2000)
    private String message;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardTemplate template = CardTemplate.CLASSIC;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 5)
    private CardLanguage language = CardLanguage.EN;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CardFont font = CardFont.ELEGANT;

    @Column(nullable = false, unique = true, length = 64)
    private String shareToken;

    @Column(nullable = false)
    private String accessCodeHash;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    private Instant openedAt;

    @Column(nullable = false)
    private int openCount;

    protected Card() {
    }

    public Card(User sender, String recipientName, String recipientEmail, String message,
                CardTemplate template, CardLanguage language, CardFont font,
                String shareToken, String accessCodeHash) {
        this.sender = sender;
        this.recipientName = recipientName;
        this.recipientEmail = recipientEmail;
        this.message = message;
        this.template = template == null ? CardTemplate.CLASSIC : template;
        this.language = language == null ? CardLanguage.EN : language;
        this.font = font == null ? CardFont.ELEGANT : font;
        this.shareToken = shareToken;
        this.accessCodeHash = accessCodeHash;
    }

    public void replaceAccessCode(String accessCodeHash) {
        this.accessCodeHash = accessCodeHash;
    }

    public Long getId() {
        return id;
    }

    public User getSender() {
        return sender;
    }

    public String getRecipientName() {
        return recipientName;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public String getMessage() {
        return message;
    }

    public CardTemplate getTemplate() {
        return template;
    }

    public CardLanguage getLanguage() {
        return language;
    }

    public CardFont getFont() {
        return font;
    }

    public String getShareToken() {
        return shareToken;
    }

    public String getAccessCodeHash() {
        return accessCodeHash;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getOpenedAt() {
        return openedAt;
    }

    public int getOpenCount() {
        return openCount;
    }
}
