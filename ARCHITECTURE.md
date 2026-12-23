# Architecture

```mermaid
flowchart LR
  U[Fan browser: React] -->|REST + JWT| API[Spring Boot REST API]
  U <-->|WebSocket /ws| HUB[LiveHub]
  API --> SVC[Match and domain services]
  SIM[Scheduled ball simulator] --> SVC
  SVC --> DB[(PostgreSQL)]
  SVC --> HUB
  SVC -. async delivery facts .-> AI[Gemini API]
  AI -. commentary/moderation .-> SVC
```

## Data model

- `app_users`: id, email (unique), password hash, display name, role.
- `balls`: id, match id, monotonic per-match sequence, innings, over, ball, simulated batter name, runs, batter runs, wickets, legal flag, event, commentary, created timestamp. Unique `(match_id, seq)` prevents duplicate sequence values.
- `predictions`: user, match, innings, over, selected bucket, awarded points. Unique `(user_id, match_id, innings, over_number)` enforces one prediction per fan per over.
- `chat_messages`: match, user, display name, text, timestamp.

## Reconnect and ordering

The browser stores the highest sequence it has applied. It reconnects to `/ws?matchId=demo&since=<lastSeq>`. The server uses a per-match lock: while holding it, it queries and sends every persisted ball with `seq > since` in ascending order, then registers the session for live fan-out. Broadcasts use the same lock. This prevents a live message from overtaking replay on that connection. The REST endpoint offers the same ordered catch-up contract.

## Score calculation

The score is derived from persisted deliveries. Runs and wickets are summed; legal balls are counted separately. Overs are displayed as `floor(legalBalls / 6).remainder`, and run rate is `runs * 6 / legalBalls`. The simulator currently emits legal balls only; extras need explicit modeling before production use.

## Prediction scoring

A prediction is accepted only before the first stored delivery of the requested innings/over. The database unique constraint prevents duplicates even under concurrent requests. A scheduled scorer waits for six legal deliveries, totals the over and awards 10 points for the exact bucket, 3 for an adjacent bucket, otherwise 0.

## Trade-offs and scaling

A single Spring Boot instance can fan out to connected sessions. Multiple instances require Redis pub/sub (or a broker) so a ball created on one instance reaches sockets connected to every other instance. At 100,000 fans, the first bottlenecks are likely connection memory, synchronous socket writes, database read/write load, and per-message fan-out. Use multiple stateless API instances, Redis/Kafka for event distribution, a horizontally scalable WebSocket gateway, connection limits/backpressure, database indexes/partitioning, caching, and load tests. This MVP does not claim to solve 100k concurrent users.
