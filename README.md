# Sure Socket

**One student reports a dead socket, a second confirms it, staff repair it, the next reader sees the date.**

<a href="scripts/check-readmes.sh"><img src="https://img.shields.io/badge/structure_check-scripts%2Fcheck--readmes.sh-2f855a?style=flat-square" alt="structure check"></a> <a href="docs/technical.md"><img src="https://img.shields.io/badge/Java-21-informational?style=flat-square" alt="java 21"></a> <img src="https://img.shields.io/badge/licence-coursework-lightgrey?style=flat-square" alt="licence">

[简体中文](README.zh-CN.md) · [繁體中文](README.zh-TW.md)

[Docs](docs/README.md) · [Technical](docs/technical.md) · [Deployment](docs/deployment.md) · [Screens](docs/screens.md)

![Find a socket: buildings, rooms, and working sockets](docs/screens/desktop/01-find-a-socket.jpg)

## What it is

Sure Socket helps HKU students choose a desk where they can charge. Open a building and room to see each socket’s last known state and the date of its last check.

The unit is the socket, not the room: a mostly-fine room is no use when the free desk is dead. Each socket carries its own code (`CPD-LG01-0001`: building, room, sequence, never reused) and history.

→ [The 90-second tour](docs/highlights.md)

## The loop

Students report what they see at the desk, and maintenance staff close repairs.

1. Open a room to see its sample sockets and check dates.
2. Report works, loose or no power. The report is saved immediately.
3. The socket changes state when the recent evidence clears both checks below.
4. Maintenance staff work the queue, oldest check first, and mark a fault repaired.
5. The next student sees the repair date and can report a later check.

![The loop: check, report, confirm, repair, check again](docs/diagrams/loop-en.png)

→ [How the loop works, step by step](docs/loop.md)

## Screens

One Vue app serves both roles. Students find sockets and file reports. Maintenance staff work the repair queue. The API checks the role required for each write.

| A room, laptop | Reporting, phone |
|---|---|
| ![A room's desks, each socket coloured by its state](docs/screens/desktop/02-room-and-plan.jpg) | ![The report form on a phone, one field per row](docs/screens/mobile/06-phone-report.jpg) |

→ [All screens, desktop and phone](docs/screens.md)

## Why the state can be trusted

Rules are few, enforced server-side; staff alone may close a repair.

- For each state, add the three highest weights from each account’s latest unresolved report in the past 72 hours. A state wins with a total of at least 1.6 and at least 1.5 times the runner-up’s total.
- A new account weighs 1.0. Two agreeing new accounts can change the state when there is no competing evidence.
- The API returns HTTP 429 for a second report by the same account on the same socket within 24 hours or after ten reports in one day.

The app flags checks older than 30 days. Sessions expire after eight hours or on restart. Demo sign-in has no rate limit.

→ [The rules, the numbers and the known limits](docs/trust.md)

## Run it

Postgres 17, the API and the Vue build start together, schema migrated, accounts seeded.

```bash
docker compose up --build -d
docker compose ps
docker compose logs -f backend
```

Open [the demo](http://localhost:8080) in your browser. The phone layout is at [/m](http://localhost:8080/m).

Password `demo1234` for `student1@connect.hku.hk` and `student2@connect.hku.hk` (the pair clears 1.6) and for `estates@hku.hk`.

→ [Deployment, environment variables and resets](docs/deployment.md)

## How it fits together

- **Backend** — Spring Boot on Java 21, PostgreSQL 17, Flyway; rules are pure functions, testable without a database.
- **Frontend** — Vue 3 and Vite, one build for both roles; the room plan is an SVG component.
- **Serving** — nginx serves the build and proxies `/api`: one origin, so CORS never applies.

→ [Architecture and the data path](docs/architecture.md)

## Documentation

| Page | Answers | Length |
|---|---|---|
| [The 90-second tour](docs/highlights.md) | What is this, who is it for, what does it look like | 2 min |
| [The loop](docs/loop.md) | Who acts at each step, and what moves a socket between states | 4 min |
| [Why the state can be trusted](docs/trust.md) | The evidence rule in numbers, the rate limits, the known limits | 5 min |
| [Features](docs/features.md) | Every capability, per role, and where to see it | 3 min |
| [Architecture](docs/architecture.md) | Three processes, the rules, and the path a report takes | 5 min |
| [Screens](docs/screens.md) | The screens, desktop and phone | 1 min |
| [Technical reference](docs/technical.md) | Schema, endpoints, rules as code, what comes next | 12 min |
| [Deployment](docs/deployment.md) | Docker, environment variables, backup, reset, failures | 6 min |

Chinese versions: [technical](docs/technical.zh-CN.md) · [technical, 繁](docs/technical.zh-TW.md) · [deployment](docs/deployment.zh-CN.md) · [deployment, 繁](docs/deployment.zh-TW.md).

## Course presentation

The final presentation covers the browser, Spring Boot and PostgreSQL architecture, socket reporting, maintenance, and reputation. It also proposes QR entry and vouchers. This build supports map or code entry and profile badges. The prototype uses a synthetic campus catalogue.

---

Coursework for HKU CCST9003, Group R21; not licensed for reuse.
