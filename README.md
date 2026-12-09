# Session Memory with Spring AI

A small Spring Boot app that shows the Spring AI Session API. Each conversation is stored as a log of events in Postgres. The model sees a "view" of that log. Compaction shrinks the view when it gets long, but it never deletes rows. A recall tool lets the model search the whole log, including turns that dropped out of the view.

Watch the video: [From Chat Memory to Sessions in Spring AI 2.1](https://youtu.be/q1NpIQLP-uI)

## Tested with

Java 27, Spring Boot 4.2.0, Spring AI 2.1.0.

## What you need

- JDK 27 (`.sdkmanrc` pins `27.0.1.1-oracle`, so `sdk env` picks it up)
- Docker, for the Postgres container
- An OpenAI API key:

```bash
export OPENAI_API_KEY=sk-your-key
```

## Run it

```bash
./mvnw spring-boot:run
```

Spring Boot's Docker Compose support starts Postgres from `compose.yaml`. The app creates the session table on startup (`initialize-schema: always`) and listens on port 8080.

## Try it

Open [requests.http](requests.http) in IntelliJ and run the requests from top to bottom. There are three groups:

| Endpoint | What it shows |
| --- | --- |
| `POST /chat/{sessionId}` | Memory per session. The same id remembers your name. A new id knows nothing. |
| `POST /compact/{sessionId}` | Compaction. After turn 4, turn 1 drops out of the view. |
| `POST /recall/{sessionId}` | Recall. The model calls `conversation_search` to find a hotel mentioned in a turn that was compacted away. |

Each request sends the message as plain text. With curl:

```bash
curl -X POST localhost:8080/chat/chat-1 -H 'Content-Type: text/plain' \
  -d "My name is Dan. Reply in one short sentence."
curl -X POST localhost:8080/chat/chat-1 -H 'Content-Type: text/plain' \
  -d "What's my name? Reply in one short sentence."
```

The second call answers "Dan". Change `chat-1` to `chat-2` and it doesn't know.

To watch the event log while you go:

```bash
docker compose exec postgres psql -U myuser -d mydatabase \
  -c "select seq, session_id, event_type, message_type, left(message_content, 60) from ai_session_event order by seq;"
```

After compaction you'll see a `COMPACTION` event. The older rows are still there.

## Where to look

- [ChatController.java](src/main/java/dev/danvega/memory/ChatController.java): `SessionAdvisors` set up once, and the session id passed per request.
- [CompactionController.java](src/main/java/dev/danvega/memory/CompactionController.java): a `TurnCountTrigger` decides when to compact, and a `WindowCompactionStrategy` decides what stays in the view.
- [RecallController.java](src/main/java/dev/danvega/memory/RecallController.java): `SessionRecallTools` plus a system prompt that tells the model older turns may be hidden.

## Good to know

- The compaction numbers are tiny on purpose (compact after 3 turns), so you can see it happen in a few requests.
- Without the system prompt in `RecallController`, the model doesn't know older turns are hidden and never searches.
- `conversation_search` matches literal phrases. "hotel, booked" is two keywords. "hotel booked" is one phrase.
- `SessionMemoryApplication` has a commented-out `InMemorySessionRepository` bean. Uncomment it to keep sessions in memory instead of Postgres. They are lost on restart.
- Each session id is a URL path value with no checks. This is demo code, not production.
