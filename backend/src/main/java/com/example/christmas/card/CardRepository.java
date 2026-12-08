package com.example.christmas.card;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CardRepository extends JpaRepository<Card, Long> {

    Optional<Card> findByShareToken(String shareToken);

    Optional<Card> findByIdAndSenderId(Long id, Long senderId);

    List<Card> findBySenderIdOrderByCreatedAtDesc(Long senderId);
}
