package com.example.christmas.card;

import com.example.christmas.card.dto.CardDetail;
import com.example.christmas.card.dto.CardSummary;
import com.example.christmas.card.dto.CreateCardRequest;
import com.example.christmas.card.dto.CreatedCardResponse;
import com.example.christmas.card.dto.OpenCardRequest;
import com.example.christmas.card.dto.RotatedCodeResponse;
import com.example.christmas.card.dto.SharedCardResponse;
import com.example.christmas.user.User;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/cards")
public class CardController {

    private final CardService cardService;

    public CardController(CardService cardService) {
        this.cardService = cardService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CreatedCardResponse create(@AuthenticationPrincipal User sender,
                                      @Valid @RequestBody CreateCardRequest request) {
        return cardService.create(sender, request);
    }

    @GetMapping
    public List<CardSummary> list(@AuthenticationPrincipal User sender) {
        return cardService.listFor(sender);
    }

    @GetMapping("/{id}")
    public CardDetail get(@AuthenticationPrincipal User sender, @PathVariable Long id) {
        return cardService.getOwned(sender, id);
    }

    @PostMapping("/{id}/code")
    public RotatedCodeResponse rotateCode(@AuthenticationPrincipal User sender, @PathVariable Long id) {
        return cardService.rotateCode(sender, id);
    }

    /** Public endpoint: the share token and access code together authorize the receiver. */
    @PostMapping("/shared/{shareToken}/open")
    public SharedCardResponse open(@PathVariable String shareToken,
                                   @Valid @RequestBody OpenCardRequest request) {
        return cardService.open(shareToken, request.accessCode());
    }
}
