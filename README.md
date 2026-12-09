# AtlasPlan

An intelligent planning optimizer I built to answer a question I kept running into on real teams: given a pile of work, a set of people with limited hours, and a tangle of dependencies, what should we actually do first — and where will the plan break?

I wanted something that plans like a person would: respect dependencies, protect the highest-priority work, stay inside each person's weekly capacity, and say plainly when something doesn't fit instead of quietly overloading someone. So I built AtlasPlan: a Spring Boot backend that optimizes a schedule and flags conflicts, plus a React dashboard that shows the plan, the conflicts, and what to do about them.

## Features

- Optimizer that schedules tasks across a planning horizon, balancing priority, dependencies, and each person's weekly capacity
- Conflict detection: over-capacity weeks, missed deadlines, missing dependencies, dependency cycles, and unassigned tasks
- Planning helper that scores and ranks suggestions for each conflict — reassign to someone with spare capacity, split a large task, or defer it — based on the plan data itself, no external service involved
- Event-driven plan updates: every plan change publishes events to an in-memory topic bus (plan-updates, task-events, conflicts), and a listener keeps the activity feed the dashboard shows
- REST API for projects, tasks, optimized plans, and the event feed
- Dashboard with the proposed schedule, conflicts, suggestions, task list, and recent plan events
- Seeds realistic demo data on first run (generic project names, no real employers or clients), so it opens with something to look at
- PostgreSQL support via a profile; the default profile runs on in-memory H2 with zero setup

## Quickstart

You need Java 21 + Maven for the backend and Node 18+ for the frontend.

Backend:

```bash
cd backend
mvn spring-boot:run
```

The API is at http://localhost:8080. Try `GET /api/projects`, then `GET /api/projects/1/plan`.

Frontend:

```bash
cd frontend
npm install
npm run dev
```

Then open the URL Vite prints (usually http://localhost:5173). The dev server proxies `/api` to the backend.

To use PostgreSQL instead of the in-memory database, start the backend with:

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.arguments=--spring.profiles.active=postgres
```

and set the connection details in `backend/src/main/resources/application-postgres.properties`.

## Project structure

```
backend/
  pom.xml                              # Spring Boot 3, Java 21, JPA + H2/PostgreSQL
  src/main/java/com/atlasplan/
    AtlasPlanApplication.java          # entry point
    model/                             # Project, TaskItem, TeamMember (JPA entities)
    repository/                        # Spring Data JPA repositories
    service/
      OptimizerService.java            # greedy scheduler: dependencies, priority, capacity
      SuggestionService.java           # scored fix-up suggestions from plan data
      PlanningService.java             # ties repos, optimizer, and events together
    events/
      EventBus.java                    # in-memory topic bus (Kafka-style, runs offline)
      PlanEventListener.java           # consumes events into the activity feed
    controller/PlanController.java     # REST endpoints
    seed/DataSeeder.java               # demo projects, tasks, and capacity
  src/main/resources/
    application.properties             # H2 default profile
    application-postgres.properties    # PostgreSQL profile
  src/test/java/com/atlasplan/         # optimizer, event bus, and API tests
frontend/
  src/
    App.tsx                  # project tabs, plan loading, mark-done wiring
    api.ts                   # typed API client
    components/Panels.tsx    # schedule table, conflicts, and suggestions
    index.css                # all styling, plain CSS
```

## How it works

The optimizer orders tasks topologically so dependencies come first, with priority as the tiebreak, then places each task in the earliest week where its assignee still has free capacity. Done tasks don't consume capacity. Anything that can't be placed — no assignee, no free capacity in the horizon, a dependency that's missing or cyclic — becomes a conflict with a reason, not a silent failure. The suggestion helper then scores fixes: reassigning to the teammate with the most spare capacity, splitting a task nobody can absorb whole, or deferring it, weighted by priority.

Plan changes are events. Updating a task publishes a task event and a "plan changed" event to the bus, and rebuilding a plan publishes the result plus one event per conflict. The bus is in-memory by design — same publish/subscribe shape as a message topic, but it runs offline with nothing to install. Swapping in a real broker later means replacing one class.

## API

| Method | Endpoint | What it does |
| ------ | -------- | ------------ |
| GET | `/api/projects` | List projects |
| GET | `/api/projects/{id}/tasks` | List a project's tasks |
| GET | `/api/projects/{id}/plan` | Optimized plan: schedule, conflicts, suggestions |
| PUT | `/api/tasks/{id}` | Update a task (publishes plan events) |
| GET | `/api/events` | Recent plan events, newest first |

## Tech stack

- Java 21, Spring Boot 3, Spring Data JPA / Hibernate
- PostgreSQL (H2 in-memory by default, for zero-setup runs)
- In-memory event bus with a Kafka-style topic model
- React 18 + TypeScript + Vite
- Plain CSS, no component library
- JUnit 5 + MockMvc tests

## License

MIT — see [LICENSE](LICENSE).
