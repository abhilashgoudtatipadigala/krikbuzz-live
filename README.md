# Krikbuzz Live

A mobile-first live cricket match centre built with Java 21, Spring Boot, PostgreSQL, React and WebSockets. The `demo` match is driven by a server-side simulator (one delivery every 2.5 seconds). This repository is the working project base for the India AI Open Round 2 submission.

## Features implemented in this version

- Signup/login with BCrypt password hashing and signed bearer JWTs.
- `FAN` role by default; an admin account is assigned only when its email matches the server-side `ADMIN_EMAIL` environment variable. `POST /api/matches/{id}/simulate` checks the role on the server.
- Persistent sequenced deliveries and `GET /api/matches/{id}/balls?since=N` replay.
- Raw WebSocket endpoint `/ws?matchId=demo&since=N`; sends replay in sequence before adding the socket to live fan-out. Messages have `type` and `seq`.
- Demo match simulator, score calculation (legal balls only), run rate.
- One prediction per user/innings/over, lock after the first ball of that over, scoring after six legal balls (10 exact, 3 adjacent bucket, otherwise 0).
- Persistent fan chat, per-user 5-message/10-second rate limit, Gemini moderation when configured with a keyword fallback, and WebSocket chat fan-out.
- Gemini ball commentary is requested asynchronously when configured. A deterministic factual line is retained if Gemini is not configured or unavailable.
- Ask the match answers score and top-scorer questions from stored delivery data and refuses unsupported questions.
- Responsive React UI with auth, scoreboard, live feed, prediction, leaderboard, chat and Ask the Match.

## Important known limitations — fix/test before submission

- This is a competition MVP, not a production-hardened 100k-user service. Redis pub/sub, horizontal scaling, load testing at 50 simultaneous clients, and robust backpressure are not implemented.
- The demo simulator assigns deliveries to a small set of sample batters; these are simulated identities, not real match participants or live cricket data.
- Gemini must be configured using `GEMINI_API_KEY` to enable actual AI commentary and AI moderation. Without it, commentary uses a factual template and moderation uses a small local fallback list. Test the configured model and moderation behavior before claiming AI coverage.
- Add integration/unit tests, improve chat moderation fallback, verify reconnect behavior under concurrent traffic, and inspect all requirements against the live deployment.
- The simulator currently produces legal deliveries only; it does not model extras or innings transitions. Player identities and batter runs are simulated.
- Bonus push notifications, offline PWA and innings summary are not implemented.

## Requirements

- Java 21
- Maven 3.9+
- Node.js 20+
- PostgreSQL 15+
- Optional Gemini API key

## Test accounts

There are no hard-coded demo credentials. Create a fan account through the signup screen. To test the admin role, set `ADMIN_EMAIL` on the backend before registering that exact email; the server assigns `ADMIN` only to that configured address. Do not publish a real admin password or secret in this README.

## Run locally (recommended: Docker)

1. Install Docker Desktop and start it.
2. Copy `.env.example` to `.env` and edit values. Set a long random `JWT_SECRET`. Set `GEMINI_API_KEY` if you have one. Set `ADMIN_EMAIL` to the email you will register as the admin account.
3. From the repository root run:

   ```bash
   docker compose up --build
   ```

4. Open the frontend at `http://localhost:5173`.
5. Register a fan account. To create the admin account, register using the exact `ADMIN_EMAIL` configured on the server. Never expose admin email configuration or JWT secret in frontend code.
6. Health check: `http://localhost:8080/api/health` should return `{"status":"ok"}`.

## Run without Docker

Start PostgreSQL and create database `krikbuzz`. In `backend`, set `DATABASE_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET`, `SIMULATOR_ENABLED`, `GEMINI_API_KEY`, `ADMIN_EMAIL`, then run `mvn spring-boot:run`. In `frontend`, set `VITE_API_URL=http://localhost:8080`, run `npm install`, then `npm run dev`.

## API contract

- `GET /api/health`
- `POST /api/auth/signup` with `{ "email", "password", "name" }`
- `POST /api/auth/login` with `{ "email", "password" }`
- `GET /api/matches`
- `GET /api/matches/{id}/balls?since=0`
- `GET /api/matches/{id}/score`
- `WS /ws?matchId=demo&since=0`
- `POST /api/matches/{id}/predictions` with `{ "innings": 1, "over": 1, "bucket": "0-5" }`
- `GET /api/matches/{id}/leaderboard`
- `POST /api/matches/{id}/chat` with `{ "text": "..." }`
- `POST /api/matches/{id}/ask` with `{ "question": "What is the total score?" }`
- `POST /api/matches/{id}/simulate` (ADMIN bearer token only)

All authenticated actions require `Authorization: Bearer <token>`.

## 50-client WebSocket smoke test

Requires Node.js 22+. After deploying the backend, run `node scripts/ws-load-test.mjs https://YOUR-BACKEND-HOST 50` from the repository root. It opens 50 WebSocket clients, waits for the next ball and checks that all receive the same sequence within one second. Record the actual output in the test log. This is a smoke test, not a full soak/load test.

## Test log

Not yet executed in this environment. Before submission, record actual results here; do not mark tests as passed unless you personally ran them:

- [ ] `mvn test`
- [ ] `npm run build`
- [ ] health endpoint returns 200
- [ ] signup/login returns token and user
- [ ] fan cannot call simulate (403); admin can
- [ ] balls endpoint returns ordered sequence and `since` excludes earlier balls
- [ ] websocket reconnect replays missed balls in order, then receives live balls
- [ ] `node scripts/ws-load-test.mjs https://YOUR-BACKEND-HOST 50` — all clients receive the same live ball within 1 second
- [ ] predictions lock at over start and score correctly
- [ ] chat rate limit and abusive-message 422
- [ ] Ask the match refuses unsupported questions
- [ ] deployed URL works in incognito and stays awake through 31 January

## AI usage log

AI assistance was used to scaffold and review portions of the code. The submitter must inspect, run, test and understand every line before submission. Update this log with the actual tools and changes you personally made.

## Current verification status (2026-12-23)

This source snapshot has **not** been successfully built or deployed in the preparation environment. Maven and Docker are not installed here, and frontend dependency installation could not complete because package-registry access timed out. Do not represent the application as tested or live until you run the checks above. The demo batter names are fictional simulator identities; they are not real match data.
