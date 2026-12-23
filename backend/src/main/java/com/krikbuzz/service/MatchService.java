
package com.krikbuzz.service;

import com.krikbuzz.model.*;
import com.krikbuzz.repo.*;
import com.krikbuzz.ws.LiveHub;

import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class MatchService {

    private final BallRepository balls;
    private final LiveHub hub;
    private final PredictionRepository predictions;
    private final AiCommentaryService ai;


    private final TransactionTemplate transactionTemplate;

    private final Map<String, Object> matchLocks = new ConcurrentHashMap<>();


    public MatchService(
        BallRepository b,
        LiveHub h,
        PredictionRepository p,
        AiCommentaryService ai,
        PlatformTransactionManager transactionManager
   ) {
        balls = b;
        hub = h;
        predictions = p;
        this.ai = ai;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
     }

    public List<Ball> after(String id, long seq) {
        return balls.findByMatchIdAndSeqGreaterThanOrderBySeqAsc(id, seq);
    }

    public List<Ball> all(String id) {
        return balls.findByMatchIdOrderBySeqAsc(id);
    }

    public Ball simulate(String id) {
    Object lock = matchLocks.computeIfAbsent(id, key -> new Object());

    synchronized (lock) {
        return Objects.requireNonNull(
        transactionTemplate.execute(
                status -> simulateInsideTransaction(id)
        )
);
    }
}

private Ball simulateInsideTransaction(String id) {

        Ball b = new Ball();
        b.matchId = id;

        Ball last = balls.findTopByMatchIdOrderBySeqDesc(id).orElse(null);

        b.seq = last == null ? 1 : last.seq + 1;
        b.innings = last == null ? 1 : last.innings;

        b.batterName = List.of(
                "A. Sharma",
                "V. Kohli",
                "S. Iyer",
                "K. Rahul",
                "H. Pandya"
        ).get(ThreadLocalRandom.current().nextInt(5));

        b.overNumber = last == null ? 1 : last.overNumber;
        b.ballInOver = last == null ? 1 : last.ballInOver + 1;

        int[] outcomes = {0, 1, 1, 2, 3, 4, 6, 0, 1, 0, 1};
        int outcome = outcomes[ThreadLocalRandom.current().nextInt(outcomes.length)];

        b.runs = outcome;
        b.batterRuns = outcome;
        b.legal = true;
        b.wickets = ThreadLocalRandom.current().nextInt(12) == 0 ? 1 : 0;

        b.event = b.wickets > 0
                ? "WICKET"
                : outcome == 4
                    ? "FOUR"
                    : outcome == 6
                        ? "SIX"
                        : "RUNS";

        if (b.ballInOver > 6) {
            b.overNumber++;
            b.ballInOver = 1;
        }

        b.commentary = "Delivery: " + b.event + ". " + b.runs + " run(s).";

        // Save the delivery inside the database transaction.
        balls.save(b);

        // Broadcast and generate commentary only after a successful commit.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        hub.broadcast(id, Map.of(
                                "type", "ball",
                                "seq", b.seq,
                                "sentAt", System.currentTimeMillis(),
                                "ball", b
                        ));

                        ai.generate(b);
                    }
                }
        );

        return b;
    }

    public Map<String, Object> score(String id) {

        List<Ball> list = all(id);

        int runs = 0;
        int w = 0;
        int legal = 0;

        Map<String, Integer> batterRuns = new HashMap<>();

        for (Ball b : list) {
            runs += b.runs;
            w += b.wickets;

            if (b.legal) {
                legal++;
            }

            if (b.batterName != null && !b.batterName.isBlank()) {
                batterRuns.merge(b.batterName, b.batterRuns, Integer::sum);
            }
        }

        Map<String, Object> topScorer = batterRuns.entrySet()
                .stream()
                .max(Map.Entry.comparingByValue())
                .<Map<String, Object>>map(e ->
                        Map.of("name", e.getKey(), "runs", e.getValue()))
                .orElse(Map.of("name", "Not available", "runs", 0));

        return Map.of(
                "matchId", id,
                "runs", runs,
                "wickets", w,
                "legalBalls", legal,
                "overs", (legal / 6) + "." + (legal % 6),
                "runRate", legal == 0
                        ? 0.0
                        : Math.round((runs * 6.0 / legal) * 100.0) / 100.0,
                "topScorer", topScorer,
                "balls", list
        );
    }
}
