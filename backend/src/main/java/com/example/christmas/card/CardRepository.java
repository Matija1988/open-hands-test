package com.example.christmas.card;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

public interface CardRepository extends JpaRepository<Card, Long> {

    Optional<Card> findByShareToken(String shareToken);

    Optional<Card> findByIdAndSenderId(Long id, Long senderId);

    List<Card> findBySenderIdOrderByCreatedAtDesc(Long senderId);

    /**
     * Increments the open counter in a single statement so concurrent opens cannot overwrite each
     * other the way a load-modify-save cycle does. {@code openedAt} keeps the first open time.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("""
            update Card c
               set c.openCount = c.openCount + 1,
                   c.openedAt = coalesce(c.openedAt, :now)
             where c.id = :id
            """)
    void recordOpen(@Param("id") Long id, @Param("now") Instant now);
}
