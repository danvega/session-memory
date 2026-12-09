package dev.danvega.memory;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.session.compaction.TurnCountTrigger;
import org.springframework.ai.session.compaction.WindowCompactionStrategy;
import org.springframework.ai.session.tool.SessionRecallTools;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RecallController {

    private final ChatClient chatClient;

    public RecallController(ChatClient.Builder builder, SessionService sessionService) {
        this.chatClient = builder
                // The model decides when to call a tool. Without this, it doesn't know older turns
                // may be hidden, so it never searches (we tried: "I don't have access to your bookings").
                // Queries are literal: "hotel booked" is ONE phrase, "hotel, booked" is two keywords.
                .defaultSystem("""
                        Older parts of this conversation may be hidden from you.
                        If the user refers to something you can't see, use the conversation_search tool before answering.
                        Search with single keywords separated by commas, like: hotel, booked
                        """)
                .defaultAdvisors(SessionAdvisors.builder(sessionService)
                        // Tiny numbers so old turns drop out of the view fast.
                        .compaction(new TurnCountTrigger(3), WindowCompactionStrategy.builder().lastTurns(2).build())
                        // Tools never see advisor params, so the session id has to reach the tool another way.
                        // This puts it in the tool context of every call. Without it you'd add, per request:
                        // .toolContext(Map.of(SessionRecallTools.SESSION_ID_CONTEXT_KEY, sessionId))
                        .sessionIdInToolContext(true)
                        .build())
                // The conversation_search tool: a keyword search over the WHOLE log,
                // including turns that compaction dropped from the view.
                .defaultTools(SessionRecallTools.builder(sessionService).build())
                .build();
    }

    @PostMapping("/recall/{sessionId}")
    public String chat(@PathVariable String sessionId, @RequestBody String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(SessionAdvisors.session(sessionId))
                .call()
                .content();
    }
}
