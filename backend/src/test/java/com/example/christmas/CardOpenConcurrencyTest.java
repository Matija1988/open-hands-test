package com.example.christmas;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.christmas.card.CardService;
import com.example.christmas.card.dto.CreateCardRequest;
import com.example.christmas.user.User;
import com.example.christmas.user.UserRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class CardOpenConcurrencyTest {

    private static final int PARALLEL_OPENS = 12;

    @Autowired
    private CardService cardService;

    @Autowired
    private UserRepository users;

    @Test
    void everyConcurrentOpenIsCounted() throws Exception {
        User sender = users.save(new User("concurrent-" + UUID.randomUUID() + "@example.test",
                "unused-hash", "Concurrent Sender"));
        var created = cardService.create(sender,
                new CreateCardRequest("Rudolph", "rudolph@example.test", "Merry Christmas", null, null, null));
        String shareToken = created.shareUrl().substring(created.shareUrl().lastIndexOf('/') + 1);

        ExecutorService pool = Executors.newFixedThreadPool(PARALLEL_OPENS);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Integer>> results = new ArrayList<>();
        try {
            for (int i = 0; i < PARALLEL_OPENS; i++) {
                results.add(pool.submit(() -> {
                    start.await();
                    return cardService.open(shareToken, created.accessCode()).openCount();
                }));
            }
            start.countDown();
            for (Future<Integer> result : results) {
                result.get(30, TimeUnit.SECONDS);
            }
        } finally {
            pool.shutdownNow();
        }

        assertThat(cardService.listFor(sender))
                .singleElement()
                .satisfies(card -> assertThat(card.openCount()).isEqualTo(PARALLEL_OPENS));
    }
}
